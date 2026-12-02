package com.councilinvoicechecker.controller;

import com.councilinvoicechecker.dto.request.ReviewDecisionRequest;
import com.councilinvoicechecker.dto.request.UpdateInvoiceRequest;
import com.councilinvoicechecker.dto.response.AuditEventResponse;
import com.councilinvoicechecker.dto.response.DocumentFile;
import com.councilinvoicechecker.dto.response.InvoiceDetailResponse;
import com.councilinvoicechecker.dto.response.InvoiceSummaryResponse;
import com.councilinvoicechecker.dto.response.PageResponse;
import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.service.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    /** Upload an invoice (PDF, PNG or JPEG). Runs the AI and all checks before returning. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<InvoiceDetailResponse> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "uploadedBy", required = false) String uploadedBy) {

        InvoiceDetailResponse created = invoiceService.upload(file, uploadedBy);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** List invoices, newest first. Optional filter: ?status=NEEDS_REVIEW */
    @GetMapping
    public PageResponse<InvoiceSummaryResponse> list(
            @RequestParam(value = "status", required = false) InvoiceStatus status,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size) {
        return invoiceService.list(status, page, size);
    }

    @GetMapping("/{id}")
    public InvoiceDetailResponse get(@PathVariable("id") Long id) {
        return invoiceService.get(id);
    }

    /** Clerk corrections. Send the full form; every check runs again. */
    @PutMapping("/{id}")
    public InvoiceDetailResponse update(@PathVariable("id") Long id,
                                        @Valid @RequestBody UpdateInvoiceRequest request) {
        return invoiceService.update(id, request);
    }

    /** Run the AI again on the stored file (e.g. after EXTRACTION_FAILED). */
    @PostMapping("/{id}/reprocess")
    public InvoiceDetailResponse reprocess(@PathVariable("id") Long id,
                                           @RequestParam(value = "requestedBy", required = false) String requestedBy) {
        return invoiceService.reprocess(id, requestedBy);
    }

    @PostMapping("/{id}/approve")
    public InvoiceDetailResponse approve(@PathVariable("id") Long id,
                                         @Valid @RequestBody ReviewDecisionRequest request) {
        return invoiceService.approve(id, request);
    }

    @PostMapping("/{id}/reject")
    public InvoiceDetailResponse reject(@PathVariable("id") Long id,
                                        @Valid @RequestBody ReviewDecisionRequest request) {
        return invoiceService.reject(id, request);
    }

    /** The original file, shown inline in the browser (used by the review screen). */
    @GetMapping("/{id}/document")
    public ResponseEntity<byte[]> document(@PathVariable("id") Long id) {
        DocumentFile file = invoiceService.getDocument(id);
        ContentDisposition disposition = ContentDisposition.inline()
                .filename(file.filename(), StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(file.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(file.content());
    }

    @GetMapping("/{id}/audit")
    public List<AuditEventResponse> audit(@PathVariable("id") Long id) {
        return invoiceService.getAuditTrail(id);
    }
}