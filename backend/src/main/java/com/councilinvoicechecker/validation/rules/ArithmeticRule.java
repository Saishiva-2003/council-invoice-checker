package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.config.ValidationProperties;
import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.LineItem;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import static com.councilinvoicechecker.util.MoneyUtil.closeEnough;
import static com.councilinvoicechecker.util.MoneyUtil.format;
import static com.councilinvoicechecker.util.MoneyUtil.orZero;
import static com.councilinvoicechecker.validation.Issues.error;
import static com.councilinvoicechecker.validation.Issues.info;
import static com.councilinvoicechecker.validation.Issues.warning;

@Component
@RequiredArgsConstructor
public class ArithmeticRule implements ValidationRule {

    private final ValidationProperties properties;

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        Invoice invoice = context.invoice();
        BigDecimal tolerance = properties.amountTolerance();
        List<ValidationIssue> issues = new ArrayList<>();

        // 1. Each line: quantity x unit price = line total
        for (LineItem line : invoice.getLineItems()) {
            if (line.getQuantity() != null && line.getUnitPrice() != null && line.getLineTotal() != null) {
                BigDecimal expected = line.getQuantity().multiply(line.getUnitPrice())
                        .setScale(2, RoundingMode.HALF_UP);
                if (!closeEnough(expected, line.getLineTotal(), tolerance)) {
                    issues.add(warning("LINE_MISMATCH", "lineItems",
                            "Line " + line.getLineNumber() + ": " + line.getQuantity().stripTrailingZeros().toPlainString()
                                    + " x " + format(line.getUnitPrice()) + " = " + format(expected)
                                    + ", but the line total says " + format(line.getLineTotal()) + "."));
                }
            }
        }

        // 2. Line totals add up to the subtotal (or to the total, if lines include VAT)
        List<LineItem> lines = invoice.getLineItems();
        boolean allLineTotalsPresent = !lines.isEmpty() && lines.stream().allMatch(l -> l.getLineTotal() != null);

        if (allLineTotalsPresent) {
            BigDecimal sum = lines.stream().map(LineItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal subtotal = invoice.getSubtotal();
            BigDecimal total = invoice.getTotalAmount();

            boolean matchesSubtotal = subtotal != null && closeEnough(sum, subtotal, tolerance);
            boolean matchesTotal = total != null && closeEnough(sum, total, tolerance);

            if ((subtotal != null || total != null) && !matchesSubtotal && !matchesTotal) {
                issues.add(warning("LINES_SUM_MISMATCH", "subtotal",
                        "Line items add up to " + format(sum) + ", but the subtotal is " + format(subtotal)
                                + " and the total is " + format(total) + ". Some lines may be missing or misread."));
            }
        } else if (!lines.isEmpty()) {
            issues.add(info("LINES_INCOMPLETE", "lineItems",
                    "Some line totals are missing, so the lines could not be added up."));
        }

        // 3. Subtotal + tax = total (the most important check)
        if (invoice.getSubtotal() != null && invoice.getTotalAmount() != null) {
            BigDecimal expectedTotal = invoice.getSubtotal().add(orZero(invoice.getTaxAmount()));
            if (!closeEnough(expectedTotal, invoice.getTotalAmount(), tolerance)) {
                issues.add(error("TOTAL_MISMATCH", "totalAmount",
                        "Subtotal " + format(invoice.getSubtotal()) + " + tax " + format(invoice.getTaxAmount())
                                + " = " + format(expectedTotal) + ", but the invoice total is "
                                + format(invoice.getTotalAmount()) + "."));
            }
        }

        // 4. Sign of the total
        BigDecimal total = invoice.getTotalAmount();
        if (total != null) {
            if (total.signum() < 0 && invoice.getDocumentType() == DocumentType.INVOICE) {
                issues.add(error("NEGATIVE_TOTAL", "totalAmount",
                        "The total is negative on an invoice. If this is a credit note, it must be handled as one."));
            } else if (total.signum() == 0) {
                issues.add(warning("ZERO_TOTAL", "totalAmount", "The invoice total is zero."));
            }
        }

        return issues;
    }
}