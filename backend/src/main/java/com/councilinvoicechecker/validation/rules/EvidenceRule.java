package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.util.VendorNameNormalizer;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.councilinvoicechecker.validation.Issues.warning;

/**
 * Catches AI "hallucinations": values that do not appear anywhere in the PDF text.
 * Only possible for digital PDFs; scans are flagged for a human comparison instead.
 */
@Component
public class EvidenceRule implements ValidationRule {

    private static final String CODE = "NOT_FOUND_IN_DOCUMENT";

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        if (!context.hasTextLayer()) {
            return List.of(warning("SCANNED_DOCUMENT", null,
                    "This is a scanned or image-only document, so the values could not be checked "
                            + "against the document text automatically. Please compare them with the original."));
        }

        Invoice invoice = context.invoice();
        String text = context.pdfInfo().text();
        String compactText = compact(text);
        List<ValidationIssue> issues = new ArrayList<>();

        if (invoice.getInvoiceNumber() != null && !compactText.contains(compact(invoice.getInvoiceNumber()))) {
            issues.add(warning(CODE, "invoiceNumber",
                    "Invoice number '" + invoice.getInvoiceNumber() + "' was not found in the document text."));
        }

        if (invoice.getTotalAmount() != null && !amountAppears(compactText, invoice.getTotalAmount())) {
            issues.add(warning(CODE, "totalAmount",
                    "Total " + invoice.getTotalAmount().toPlainString() + " was not found in the document text."));
        }

        String vendor = VendorNameNormalizer.normalize(invoice.getVendorName());
        String normalizedText = VendorNameNormalizer.normalize(text);
        if (vendor != null && normalizedText != null && !normalizedText.contains(vendor)) {
            issues.add(warning(CODE, "vendorName",
                    "Supplier name '" + invoice.getVendorName() + "' was not found in the document text."));
        }

        return issues;
    }

    /** Lower case, no whitespace: "INV - 001" and "inv-001" compare equal. */
    private String compact(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    /** Accepts 1234.50, 1,234.50 and, for whole amounts, 1234 / 1,234. */
    private boolean amountAppears(String compactText, BigDecimal amount) {
        BigDecimal abs = amount.abs().setScale(2, RoundingMode.HALF_UP);
        List<String> variants = new ArrayList<>();
        variants.add(abs.toPlainString());
        variants.add(String.format(Locale.UK, "%,.2f", abs));
        if (abs.stripTrailingZeros().scale() <= 0) {
            long whole = abs.longValue();
            variants.add(Long.toString(whole));
            variants.add(String.format(Locale.UK, "%,d", whole));
        }
        return variants.stream().anyMatch(compactText::contains);
    }
}