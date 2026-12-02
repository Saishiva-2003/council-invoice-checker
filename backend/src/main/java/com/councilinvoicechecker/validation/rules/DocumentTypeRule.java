package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import org.springframework.stereotype.Component;

import java.util.List;

import static com.councilinvoicechecker.validation.Issues.error;
import static com.councilinvoicechecker.validation.Issues.warning;

@Component
public class DocumentTypeRule implements ValidationRule {

    private static final String CODE = "DOCUMENT_TYPE";

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        DocumentType type = context.invoice().getDocumentType();

        if (type == null) {
            return List.of(warning(CODE, "documentType", "Could not tell what kind of document this is."));
        }
        return switch (type) {
            case INVOICE -> List.of();
            case CREDIT_NOTE -> List.of(warning(CODE, "documentType",
                    "This is a credit note. Check it is matched to the original invoice before processing."));
            case RECEIPT, STATEMENT, OTHER -> List.of(error(CODE, "documentType",
                    "This does not look like a supplier invoice (detected: " + type + "). It should not be paid as an invoice."));
        };
    }
}