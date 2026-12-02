package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.config.ValidationProperties;
import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.councilinvoicechecker.validation.Issues.error;
import static com.councilinvoicechecker.validation.Issues.info;
import static com.councilinvoicechecker.validation.Issues.warning;

@Component
@RequiredArgsConstructor
public class DateRule implements ValidationRule {

    // 03/04/2026, 3-4-26, 03.04.2026
    private static final Pattern NUMERIC_DATE =
            Pattern.compile("^\\s*(\\d{1,2})[/.\\-](\\d{1,2})[/.\\-](\\d{2,4})\\s*$");

    private final Clock clock;
    private final ValidationProperties properties;

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        Invoice invoice = context.invoice();
        LocalDate today = LocalDate.now(clock);
        LocalDate invoiceDate = invoice.getInvoiceDate();
        LocalDate dueDate = invoice.getDueDate();
        List<ValidationIssue> issues = new ArrayList<>();

        if (invoiceDate != null) {
            if (invoiceDate.isAfter(today)) {
                issues.add(error("FUTURE_DATE", "invoiceDate",
                        "Invoice date " + invoiceDate + " is in the future."));
            } else if (invoiceDate.isBefore(today.minusDays(properties.maxInvoiceAgeDays()))) {
                issues.add(warning("OLD_INVOICE", "invoiceDate",
                        "Invoice date " + invoiceDate + " is more than " + properties.maxInvoiceAgeDays()
                                + " days old. Check it has not already been paid."));
            }
        }

        if (invoiceDate != null && dueDate != null && dueDate.isBefore(invoiceDate)) {
            issues.add(warning("DUE_BEFORE_INVOICE", "dueDate",
                    "Due date " + dueDate + " is before the invoice date " + invoiceDate + "."));
        }

        if (dueDate != null && dueDate.isBefore(today)) {
            issues.add(info("OVERDUE", "dueDate", "Payment was due on " + dueDate + "."));
        }

        // dd/mm vs mm/dd ambiguity, using the date exactly as printed
        ExtractedInvoice extracted = context.extracted();
        if (extracted != null) {
            checkAmbiguous(extracted.invoiceDateAsPrinted(), "invoiceDate", issues);
            checkAmbiguous(extracted.dueDateAsPrinted(), "dueDate", issues);
        }

        return issues;
    }

    private void checkAmbiguous(String printed, String field, List<ValidationIssue> issues) {
        if (printed == null) {
            return;
        }
        Matcher m = NUMERIC_DATE.matcher(printed);
        if (m.matches()) {
            int first = Integer.parseInt(m.group(1));
            int second = Integer.parseInt(m.group(2));
            if (first <= 12 && second <= 12 && first != second) {
                issues.add(warning("AMBIGUOUS_DATE", field,
                        "The date '" + printed.trim() + "' could be day/month or month/day. "
                                + "It was read as day/month (UK format). Please confirm."));
            }
        }
    }
}