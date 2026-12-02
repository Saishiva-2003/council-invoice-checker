package com.councilinvoicechecker.serviceimpl;

import com.councilinvoicechecker.ai.InvoiceExtractionService;
import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.dto.ai.ExtractionResult;
import com.councilinvoicechecker.dto.request.LineItemRequest;
import com.councilinvoicechecker.dto.request.ReviewDecisionRequest;
import com.councilinvoicechecker.dto.request.UpdateInvoiceRequest;
import com.councilinvoicechecker.dto.response.AuditEventResponse;
import com.councilinvoicechecker.dto.response.DocumentFile;
import com.councilinvoicechecker.dto.response.InvoiceDetailResponse;
import com.councilinvoicechecker.dto.response.InvoiceSummaryResponse;
import com.councilinvoicechecker.dto.response.PageResponse;
import com.councilinvoicechecker.enums.AuditEventType;
import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.enums.Severity;
import com.councilinvoicechecker.exception.AiExtractionException;
import com.councilinvoicechecker.exception.InvalidFileException;
import com.councilinvoicechecker.exception.InvalidStateException;
import com.councilinvoicechecker.exception.ResourceNotFoundException;
import com.councilinvoicechecker.mapper.ExtractionMapper;
import com.councilinvoicechecker.mapper.InvoiceMapper;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.InvoiceDocument;
import com.councilinvoicechecker.model.LineItem;
import com.councilinvoicechecker.repository.AuditEventRepository;
import com.councilinvoicechecker.repository.InvoiceDocumentRepository;
import com.councilinvoicechecker.repository.InvoiceRepository;
import com.councilinvoicechecker.service.AuditService;
import com.councilinvoicechecker.service.InvoiceService;
import com.councilinvoicechecker.util.FileTypeDetector;
import com.councilinvoicechecker.util.HashUtil;
import com.councilinvoicechecker.util.PdfInfo;
import com.councilinvoicechecker.util.PdfInspector;
import com.councilinvoicechecker.util.VendorNameNormalizer;
import com.councilinvoicechecker.validation.InvoiceValidator;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationOutcome;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.converter.BeanOutputConverter;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Service
public class InvoiceServiceImpl implements InvoiceService {

    private static final Logger log = LoggerFactory.getLogger(InvoiceServiceImpl.class);

    private static final int MAX_PAGES = 20;          // assumption: real invoices are short
    private static final int MAX_PAGE_SIZE = 100;     // list endpoint
    private static final int MAX_RAW_IN_ERROR = 2000; // chars of a bad AI answer kept for debugging

    private static final Set<InvoiceStatus> FINAL_STATUSES =
            EnumSet.of(InvoiceStatus.APPROVED, InvoiceStatus.REJECTED);
    private static final Set<InvoiceStatus> APPROVABLE_STATUSES =
            EnumSet.of(InvoiceStatus.READY_FOR_APPROVAL, InvoiceStatus.NEEDS_REVIEW);

    private final InvoiceRepository invoiceRepository;
    private final InvoiceDocumentRepository documentRepository;
    private final AuditEventRepository auditEventRepository;
    private final InvoiceExtractionService extractionService;
    private final PdfInspector pdfInspector;
    private final InvoiceValidator validator;
    private final ExtractionMapper extractionMapper;
    private final InvoiceMapper invoiceMapper;
    private final AuditService auditService;
    private final TransactionTemplate writeTx;
    private final TransactionTemplate readTx;

    public InvoiceServiceImpl(InvoiceRepository invoiceRepository,
                              InvoiceDocumentRepository documentRepository,
                              AuditEventRepository auditEventRepository,
                              InvoiceExtractionService extractionService,
                              PdfInspector pdfInspector,
                              InvoiceValidator validator,
                              ExtractionMapper extractionMapper,
                              InvoiceMapper invoiceMapper,
                              AuditService auditService,
                              PlatformTransactionManager transactionManager) {
        this.invoiceRepository = invoiceRepository;
        this.documentRepository = documentRepository;
        this.auditEventRepository = auditEventRepository;
        this.extractionService = extractionService;
        this.pdfInspector = pdfInspector;
        this.validator = validator;
        this.extractionMapper = extractionMapper;
        this.invoiceMapper = invoiceMapper;
        this.auditService = auditService;
        this.writeTx = new TransactionTemplate(transactionManager);
        this.readTx = new TransactionTemplate(transactionManager);
        this.readTx.setReadOnly(true);
    }

    // =====================================================================
    // Upload
    // =====================================================================

    @Override
    public InvoiceDetailResponse upload(MultipartFile file, String uploadedBy) {
        String actor = actorOrDefault(uploadedBy);
        byte[] bytes = readBytes(file);

        // Never trust the browser's Content-Type: check the real bytes
        String contentType = FileTypeDetector.detect(bytes)
                .orElseThrow(() -> new InvalidFileException("Only PDF, PNG and JPEG files are supported."));

        PdfInfo pdfInfo = FileTypeDetector.PDF.equals(contentType) ? pdfInspector.inspect(bytes) : null;
        if (pdfInfo != null && pdfInfo.pageCount() > MAX_PAGES) {
            throw new InvalidFileException("This PDF has " + pdfInfo.pageCount()
                    + " pages. The limit is " + MAX_PAGES + " pages per invoice.");
        }

        String fileHash = HashUtil.sha256Hex(bytes);
        String filename = safeFilename(file.getOriginalFilename());

        // The AI call can take several seconds, so it runs OUTSIDE any database transaction
        ExtractionAttempt attempt = extract(bytes, contentType);

        Long id = writeTx.execute(status -> {
            Invoice invoice = new Invoice();
            invoice.setOriginalFilename(filename);
            invoice.setContentType(contentType);
            invoice.setFileSizeBytes((long) bytes.length);
            invoice.setFileHash(fileHash);
            invoice.setPageCount(pdfInfo == null ? 1 : pdfInfo.pageCount());
            invoice.setStatus(InvoiceStatus.UPLOADED);
            Invoice saved = invoiceRepository.save(invoice);

            InvoiceDocument document = new InvoiceDocument();
            document.setInvoice(saved);
            document.setContent(bytes);
            documentRepository.save(document);

            auditService.record(saved, AuditEventType.UPLOADED, actor, "File: " + filename);
            applyExtractionAndValidate(saved, attempt, pdfInfo, null);
            return saved.getId();
        });

        log.info("Invoice {} uploaded by {}", id, actor);
        return detail(id);
    }

    // =====================================================================
    // Read
    // =====================================================================

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InvoiceSummaryResponse> list(InvoiceStatus status, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), MAX_PAGE_SIZE));
        Page<Invoice> result = (status == null)
                ? invoiceRepository.findAllByOrderByCreatedAtDesc(pageable)
                : invoiceRepository.findByStatusOrderByCreatedAtDesc(status, pageable);
        return PageResponse.from(result.map(invoiceMapper::toSummary));
    }

    @Override
    @Transactional(readOnly = true)
    public InvoiceDetailResponse get(Long id) {
        return invoiceMapper.toDetail(load(id));
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentFile getDocument(Long id) {
        Invoice invoice = load(id);
        InvoiceDocument document = documentRepository.findByInvoiceId(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document for invoice", id));
        return new DocumentFile(invoice.getOriginalFilename(), invoice.getContentType(), document.getContent());
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditEventResponse> getAuditTrail(Long id) {
        load(id); // 404 if the invoice does not exist
        return auditEventRepository.findByInvoiceIdOrderByCreatedAtAsc(id).stream()
                .map(invoiceMapper::toAudit)
                .toList();
    }

    // =====================================================================
    // Clerk edits
    // =====================================================================

    @Override
    @Transactional
    public InvoiceDetailResponse update(Long id, UpdateInvoiceRequest request) {
        Invoice invoice = load(id);
        checkVersion(invoice, request.version());
        if (FINAL_STATUSES.contains(invoice.getStatus())) {
            throw new InvalidStateException("Invoice cannot be edited",
                    "This invoice is " + invoice.getStatus() + " and can no longer be changed.");
        }

        String actor = actorOrDefault(request.actor());
        String note = request.note();

        change(invoice, "vendorName", invoice.getVendorName(),
                ExtractionMapper.text(request.vendorName(), 255), invoice::setVendorName, actor, note);
        invoice.setVendorNameNormalized(
                ExtractionMapper.text(VendorNameNormalizer.normalize(invoice.getVendorName()), 255));

        change(invoice, "vendorAddress", invoice.getVendorAddress(),
                ExtractionMapper.text(request.vendorAddress(), 500), invoice::setVendorAddress, actor, note);
        change(invoice, "vendorTaxId", invoice.getVendorTaxId(),
                ExtractionMapper.text(request.vendorTaxId(), 50), invoice::setVendorTaxId, actor, note);
        change(invoice, "invoiceNumber", invoice.getInvoiceNumber(),
                ExtractionMapper.text(request.invoiceNumber(), 100), invoice::setInvoiceNumber, actor, note);
        change(invoice, "poNumber", invoice.getPoNumber(),
                ExtractionMapper.text(request.poNumber(), 100), invoice::setPoNumber, actor, note);
        change(invoice, "invoiceDate", invoice.getInvoiceDate(),
                request.invoiceDate(), invoice::setInvoiceDate, actor, note);
        change(invoice, "dueDate", invoice.getDueDate(),
                request.dueDate(), invoice::setDueDate, actor, note);
        change(invoice, "currency", invoice.getCurrency(),
                ExtractionMapper.currency(request.currency()), invoice::setCurrency, actor, note);
        change(invoice, "subtotal", invoice.getSubtotal(),
                ExtractionMapper.money(request.subtotal()), invoice::setSubtotal, actor, note);
        change(invoice, "taxAmount", invoice.getTaxAmount(),
                ExtractionMapper.money(request.taxAmount()), invoice::setTaxAmount, actor, note);
        change(invoice, "totalAmount", invoice.getTotalAmount(),
                ExtractionMapper.money(request.totalAmount()), invoice::setTotalAmount, actor, note);

        // null = leave line items as they are; empty list = remove all
        if (request.lineItems() != null) {
            List<LineItem> newLines = toLineItems(request.lineItems());
            if (!lineKey(invoice.getLineItems()).equals(lineKey(newLines))) {
                String before = lineSummary(invoice.getLineItems());
                invoice.replaceLineItems(newLines);
                auditService.record(invoice, AuditEventType.FIELD_EDITED, actor,
                        "lineItems", before, lineSummary(newLines), note);
            }
        }

        revalidate(invoice);
        invoiceRepository.saveAndFlush(invoice);   // flush so the response has the new version number
        return invoiceMapper.toDetail(invoice);
    }

    // =====================================================================
    // Re-run the AI
    // =====================================================================

    @Override
    public InvoiceDetailResponse reprocess(Long id, String requestedBy) {
        String actor = actorOrDefault(requestedBy);

        StoredFile stored = readTx.execute(status -> {
            Invoice invoice = load(id);
            if (FINAL_STATUSES.contains(invoice.getStatus())) {
                throw new InvalidStateException("Invoice cannot be re-processed",
                        "This invoice is " + invoice.getStatus() + " and can no longer be changed.");
            }
            InvoiceDocument document = documentRepository.findByInvoiceId(id)
                    .orElseThrow(() -> new ResourceNotFoundException("Document for invoice", id));
            return new StoredFile(document.getContent(), invoice.getContentType());
        });

        PdfInfo pdfInfo = FileTypeDetector.PDF.equals(stored.contentType())
                ? pdfInspector.inspect(stored.content()) : null;

        ExtractionAttempt attempt = extract(stored.content(), stored.contentType()); // outside any transaction

        writeTx.executeWithoutResult(status -> {
            Invoice invoice = load(id);
            applyExtractionAndValidate(invoice, attempt, pdfInfo, "Re-processed at the request of " + actor);
        });

        return detail(id);
    }

    // =====================================================================
    // Decisions
    // =====================================================================

    @Override
    @Transactional(noRollbackFor = InvalidStateException.class)
    public InvoiceDetailResponse approve(Long id, ReviewDecisionRequest request) {
        Invoice invoice = load(id);
        checkVersion(invoice, request.version());

        if (!APPROVABLE_STATUSES.contains(invoice.getStatus())) {
            throw new InvalidStateException("Invoice cannot be approved", notApprovableReason(invoice.getStatus()));
        }

        // Check again at the moment of approval: e.g. a duplicate may have been uploaded since.
        // (noRollbackFor keeps the refreshed issues even if we refuse below.)
        revalidate(invoice);
        if (invoice.getStatus() == InvoiceStatus.BLOCKED) {
            invoiceRepository.saveAndFlush(invoice);
            throw new InvalidStateException("Invoice cannot be approved",
                    "New problems were found when re-checking this invoice. Please review the errors.");
        }

        String note = ExtractionMapper.text(request.note(), 1000);
        if (invoice.getStatus() == InvoiceStatus.NEEDS_REVIEW && note == null) {
            throw new InvalidStateException("Note required",
                    "This invoice has warnings. Add a note saying what you checked before approving it.");
        }

        String actor = actorOrDefault(request.actor());
        invoice.setStatus(InvoiceStatus.APPROVED);
        invoice.setReviewedBy(actor);
        invoice.setReviewedAt(LocalDateTime.now());
        invoice.setReviewNote(note);
        auditService.record(invoice, AuditEventType.APPROVED, actor, note);

        invoiceRepository.saveAndFlush(invoice);
        log.info("Invoice {} approved by {}", id, actor);
        return invoiceMapper.toDetail(invoice);
    }

    @Override
    @Transactional
    public InvoiceDetailResponse reject(Long id, ReviewDecisionRequest request) {
        Invoice invoice = load(id);
        checkVersion(invoice, request.version());

        if (FINAL_STATUSES.contains(invoice.getStatus())) {
            throw new InvalidStateException("Invoice cannot be rejected",
                    "This invoice is already " + invoice.getStatus() + ".");
        }

        String note = ExtractionMapper.text(request.note(), 1000);
        if (note == null) {
            throw new InvalidStateException("Reason required", "Please give a reason for rejecting this invoice.");
        }

        String actor = actorOrDefault(request.actor());
        invoice.setStatus(InvoiceStatus.REJECTED);
        invoice.setReviewedBy(actor);
        invoice.setReviewedAt(LocalDateTime.now());
        invoice.setReviewNote(note);
        auditService.record(invoice, AuditEventType.REJECTED, actor, note);

        invoiceRepository.saveAndFlush(invoice);
        log.info("Invoice {} rejected by {}", id, actor);
        return invoiceMapper.toDetail(invoice);
    }

    // =====================================================================
    // Helpers: AI + validation
    // =====================================================================

    private ExtractionAttempt extract(byte[] bytes, String contentType) {
        try {
            return new ExtractionAttempt(extractionService.extract(bytes, contentType), null, null);
        } catch (AiExtractionException ex) {
            log.warn("AI extraction failed: {}", ex.getMessage());
            return new ExtractionAttempt(null, ex.getMessage(), ex.getRawResponse());
        }
    }

    /** Must be called inside a write transaction. */
    private void applyExtractionAndValidate(Invoice invoice, ExtractionAttempt attempt, PdfInfo pdfInfo, String note) {
        if (attempt.result() == null) {
            invoice.setStatus(InvoiceStatus.EXTRACTION_FAILED);
            invoice.setExtractionError(errorText(attempt));
            invoice.replaceValidationIssues(List.of());
            auditService.record(invoice, AuditEventType.EXTRACTION_FAILED, AuditService.SYSTEM_ACTOR,
                    note == null ? attempt.error() : note + ". " + attempt.error());
            return;
        }

        ExtractionResult result = attempt.result();
        extractionMapper.apply(result.data(), invoice);
        invoice.setAiModel(ExtractionMapper.text(result.model(), 100));
        invoice.setRawAiResponse(toJsonOrNull(result.rawResponse()));
        invoice.setExtractionError(null);
        auditService.record(invoice, AuditEventType.EXTRACTED, AuditService.SYSTEM_ACTOR,
                (note == null ? "" : note + ". ") + "Model: " + result.model());

        validate(invoice, result.data(), pdfInfo);
    }

    /** Re-run every check using the stored file and stored AI answer. */
    private void revalidate(Invoice invoice) {
        validate(invoice, storedExtraction(invoice), storedPdfInfo(invoice));
    }

    private void validate(Invoice invoice, ExtractedInvoice extracted, PdfInfo pdfInfo) {
        InvoiceStatus before = invoice.getStatus();
        ValidationOutcome outcome = validator.validate(new ValidationContext(invoice, extracted, pdfInfo));
        invoice.replaceValidationIssues(outcome.issues());
        invoice.setStatus(outcome.status());

        long errors = outcome.issues().stream().filter(i -> i.getSeverity() == Severity.ERROR).count();
        long warnings = outcome.issues().stream().filter(i -> i.getSeverity() == Severity.WARNING).count();
        auditService.record(invoice, AuditEventType.VALIDATED, AuditService.SYSTEM_ACTOR,
                "status", String.valueOf(before), outcome.status().name(),
                errors + " error(s), " + warnings + " warning(s)");
    }

    private PdfInfo storedPdfInfo(Invoice invoice) {
        if (!FileTypeDetector.PDF.equals(invoice.getContentType())) {
            return null;
        }
        return documentRepository.findByInvoiceId(invoice.getId())
                .map(document -> {
                    try {
                        return pdfInspector.inspect(document.getContent());
                    } catch (RuntimeException ex) {
                        log.warn("Could not re-read PDF for invoice {}", invoice.getId(), ex);
                        return null;
                    }
                })
                .orElse(null);
    }

    private ExtractedInvoice storedExtraction(Invoice invoice) {
        String raw = invoice.getRawAiResponse();
        if (raw == null) {
            return null;
        }
        try {
            return new BeanOutputConverter<>(ExtractedInvoice.class).convert(raw);
        } catch (RuntimeException ex) {
            log.warn("Could not re-read stored AI response for invoice {}", invoice.getId(), ex);
            return null;
        }
    }

    // =====================================================================
    // Helpers: general
    // =====================================================================

    private Invoice load(Long id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Invoice", id));
    }

    /** Read an invoice in its own read-only transaction (lazy collections need one). */
    private InvoiceDetailResponse detail(Long id) {
        return readTx.execute(status -> invoiceMapper.toDetail(load(id)));
    }

    private void checkVersion(Invoice invoice, Integer expectedVersion) {
        if (expectedVersion == null || !expectedVersion.equals(invoice.getVersion())) {
            throw new OptimisticLockingFailureException(
                    "Invoice " + invoice.getId() + " was changed by someone else.");
        }
    }

    /** Set the field and write an audit row, but only if the value really changed. */
    private <T> void change(Invoice invoice, String field, T oldValue, T newValue,
                            Consumer<T> setter, String actor, String note) {
        if (sameValue(oldValue, newValue)) {
            return;
        }
        setter.accept(newValue);
        auditService.record(invoice, AuditEventType.FIELD_EDITED, actor,
                field, display(oldValue), display(newValue), note);
    }

    private static boolean sameValue(Object a, Object b) {
        if (a instanceof BigDecimal x && b instanceof BigDecimal y) {
            return x.compareTo(y) == 0;   // 100.0 and 100.00 are the same amount
        }
        return Objects.equals(a, b);
    }

    private static String display(Object value) {
        if (value == null) {
            return null;
        }
        return value instanceof BigDecimal amount ? amount.toPlainString() : value.toString();
    }

    private List<LineItem> toLineItems(List<LineItemRequest> requests) {
        List<LineItem> lines = new ArrayList<>();
        int lineNumber = 1;
        for (LineItemRequest request : requests) {
            if (request == null) {
                continue;
            }
            LineItem line = new LineItem();
            line.setLineNumber(lineNumber++);
            line.setDescription(ExtractionMapper.text(request.description(), 1000));
            line.setQuantity(request.quantity());
            line.setUnitPrice(request.unitPrice());
            line.setTaxRate(request.taxRate());
            line.setLineTotal(ExtractionMapper.money(request.lineTotal()));
            lines.add(line);
        }
        return lines;
    }

    /** Exact content of the lines, used to detect a real change. */
    private static String lineKey(List<LineItem> lines) {
        return lines.stream()
                .map(l -> l.getLineNumber() + "|" + l.getDescription() + "|" + plain(l.getQuantity()) + "|"
                        + plain(l.getUnitPrice()) + "|" + plain(l.getTaxRate()) + "|" + plain(l.getLineTotal()))
                .collect(Collectors.joining("\n"));
    }

    /** Short human-readable version for the audit trail. */
    private static String lineSummary(List<LineItem> lines) {
        BigDecimal sum = lines.stream()
                .map(LineItem::getLineTotal)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return lines.size() + " line(s), line totals " + sum.toPlainString();
    }

    private static String plain(BigDecimal value) {
        return value == null ? "" : value.stripTrailingZeros().toPlainString();
    }

    private static byte[] readBytes(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileException("Please choose a file to upload.");
        }
        try {
            return file.getBytes();
        } catch (IOException ex) {
            throw new InvalidFileException("The file could not be read.", ex);
        }
    }

    /** "C:\Users\me\inv 1.pdf" -> "inv 1.pdf", max 255 characters. */
    private static String safeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "invoice";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1).strip();
        if (name.isEmpty()) {
            return "invoice";
        }
        return name.length() > 255 ? name.substring(name.length() - 255) : name;
    }

    private static String actorOrDefault(String actor) {
        String clean = ExtractionMapper.text(actor, 100);
        return clean == null ? "unknown clerk" : clean;
    }

    private static String notApprovableReason(InvoiceStatus status) {
        return switch (status) {
            case BLOCKED -> "This invoice has errors. Fix them (or reject the invoice) before approving.";
            case APPROVED -> "This invoice is already approved.";
            case REJECTED -> "This invoice was rejected.";
            case UPLOADED, EXTRACTION_FAILED ->
                    "This invoice has not been checked yet. Enter or correct the details and save to run the checks.";
            default -> "This invoice cannot be approved in its current state.";
        };
    }

    private static String errorText(ExtractionAttempt attempt) {
        String raw = attempt.rawResponse();
        if (raw == null || raw.isBlank()) {
            return attempt.error();
        }
        String cut = raw.length() > MAX_RAW_IN_ERROR ? raw.substring(0, MAX_RAW_IN_ERROR) + "..." : raw;
        return attempt.error() + "\n\nAI response (start):\n" + cut;
    }

    /**
     * The AI sometimes wraps JSON in ```json ... ``` fences. MySQL's JSON column only accepts
     * pure JSON, so strip the fences; if it still isn't an object, don't store it.
     */
    static String toJsonOrNull(String raw) {
        if (raw == null) {
            return null;
        }
        String text = raw.strip();
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            text = firstNewline >= 0 ? text.substring(firstNewline + 1) : "";
            if (text.endsWith("```")) {
                text = text.substring(0, text.length() - 3);
            }
            text = text.strip();
        }
        return text.startsWith("{") && text.endsWith("}") ? text : null;
    }

    // Small value holders used only inside this class
    private record ExtractionAttempt(ExtractionResult result, String error, String rawResponse) {
    }

    private record StoredFile(byte[] content, String contentType) {
    }
}