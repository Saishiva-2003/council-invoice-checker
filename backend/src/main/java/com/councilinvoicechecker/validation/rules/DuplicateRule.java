package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.config.ValidationProperties;
import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.repository.InvoiceRepository;
import com.councilinvoicechecker.util.MoneyUtil;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.councilinvoicechecker.validation.Issues.error;
import static com.councilinvoicechecker.validation.Issues.warning;

@Component
@RequiredArgsConstructor
public class DuplicateRule implements ValidationRule {

    private final InvoiceRepository invoiceRepository;
    private final ValidationProperties properties;

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        Invoice invoice = context.invoice();
        Long selfId = invoice.getId() == null ? -1L : invoice.getId();
        List<ValidationIssue> issues = new ArrayList<>();
        Set<Long> alreadyReported = new HashSet<>();

        // 1. Exact same file
        List<Invoice> sameFile = active(invoiceRepository.findByFileHashAndIdNot(invoice.getFileHash(), selfId));
        if (!sameFile.isEmpty()) {
            issues.add(error("DUPLICATE_FILE", null,
                    "This exact file was already uploaded: " + describe(sameFile) + "."));
            sameFile.forEach(i -> alreadyReported.add(i.getId()));
        }

        String vendor = invoice.getVendorNameNormalized();

        // 2. Same supplier + same invoice number
        if (vendor != null && invoice.getInvoiceNumber() != null) {
            List<Invoice> sameNumber = active(invoiceRepository
                    .findByVendorNameNormalizedAndInvoiceNumberIgnoreCaseAndIdNot(vendor, invoice.getInvoiceNumber(), selfId));
            if (!sameNumber.isEmpty()) {
                issues.add(error("DUPLICATE_INVOICE_NUMBER", "invoiceNumber",
                        "Invoice number " + invoice.getInvoiceNumber() + " from this supplier already exists: "
                                + describe(sameNumber) + "."));
                sameNumber.forEach(i -> alreadyReported.add(i.getId()));
            }
        }

        // 3. Same supplier + same total within N days (possibly re-sent with a new number)
        if (vendor != null && invoice.getTotalAmount() != null && invoice.getInvoiceDate() != null) {
            int days = properties.duplicateWindowDays();
            List<Invoice> similar = active(invoiceRepository
                    .findByVendorNameNormalizedAndTotalAmountAndInvoiceDateBetweenAndIdNot(
                            vendor, invoice.getTotalAmount(),
                            invoice.getInvoiceDate().minusDays(days), invoice.getInvoiceDate().plusDays(days),
                            selfId))
                    .stream().filter(i -> !alreadyReported.contains(i.getId())).toList();
            if (!similar.isEmpty()) {
                issues.add(warning("POSSIBLE_DUPLICATE", "totalAmount",
                        "Same supplier and same total (" + MoneyUtil.format(invoice.getTotalAmount())
                                + ") within " + days + " days: " + describe(similar)
                                + ". Check this is not the same invoice sent again."));
            }
        }

        return issues;
    }

    // Rejected invoices are not real duplicates
    private List<Invoice> active(List<Invoice> invoices) {
        return invoices.stream().filter(i -> i.getStatus() != InvoiceStatus.REJECTED).toList();
    }

    private String describe(List<Invoice> invoices) {
        return invoices.stream()
                .map(i -> "#" + i.getId() + " (" + i.getStatus() + ")")
                .collect(Collectors.joining(", "));
    }
}