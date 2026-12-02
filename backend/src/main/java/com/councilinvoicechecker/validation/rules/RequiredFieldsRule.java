package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

import static com.councilinvoicechecker.validation.Issues.error;
import static com.councilinvoicechecker.validation.Issues.warning;

@Component
public class RequiredFieldsRule implements ValidationRule {

    private static final String CODE = "MISSING_FIELD";

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        Invoice invoice = context.invoice();
        List<ValidationIssue> issues = new ArrayList<>();

        if (isBlank(invoice.getVendorName())) {
            issues.add(error(CODE, "vendorName", "Supplier name is missing."));
        }
        if (isBlank(invoice.getInvoiceNumber())) {
            issues.add(error(CODE, "invoiceNumber", "Invoice number is missing."));
        }
        if (invoice.getInvoiceDate() == null) {
            issues.add(error(CODE, "invoiceDate", "Invoice date is missing or could not be read."));
        }
        if (invoice.getTotalAmount() == null) {
            issues.add(error(CODE, "totalAmount", "Total amount is missing."));
        }
        if (isBlank(invoice.getCurrency())) {
            issues.add(warning(CODE, "currency", "Currency could not be identified."));
        }
        if (invoice.getLineItems().isEmpty()) {
            issues.add(warning(CODE, "lineItems", "No line items were found."));
        }
        return issues;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}