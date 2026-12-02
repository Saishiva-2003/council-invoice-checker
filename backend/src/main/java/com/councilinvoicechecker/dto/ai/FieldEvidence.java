package com.councilinvoicechecker.dto.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

public record FieldEvidence(

        @JsonPropertyDescription("Field name, one of: vendorName, invoiceNumber, invoiceDate, dueDate, subtotal, taxAmount, totalAmount.")
        String field,

        @JsonPropertyDescription("The exact text copied from the document that this value was read from.")
        String sourceText
) {
}