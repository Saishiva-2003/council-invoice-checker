package com.councilinvoicechecker.dto.ai;

import com.councilinvoicechecker.enums.DocumentType;
import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.math.BigDecimal;
import java.util.List;

/**
 * Exactly what we ask the AI to return. Nothing here is trusted yet;
 * the validation layer checks it before a clerk sees a status.
 */
public record ExtractedInvoice(

        @JsonPropertyDescription("INVOICE, CREDIT_NOTE, RECEIPT, STATEMENT or OTHER (anything that is not a supplier invoice).")
        DocumentType documentType,

        @JsonPropertyDescription("Supplier (seller) company name exactly as printed. NOT the council/customer. Null if not found.")
        String vendorName,

        @JsonPropertyDescription("Supplier address as one line. Null if not found.")
        String vendorAddress,

        @JsonPropertyDescription("Supplier VAT / tax registration number. Null if not printed.")
        String vendorTaxId,

        @JsonPropertyDescription("Invoice number exactly as printed. Null if not found.")
        String invoiceNumber,

        @JsonPropertyDescription("Purchase order (PO) number if printed, otherwise null.")
        String poNumber,

        @JsonPropertyDescription("Invoice date converted to yyyy-MM-dd. Null if not found.")
        String invoiceDate,

        @JsonPropertyDescription("Invoice date exactly as printed, e.g. '03/04/2026' or '3rd April 2026'.")
        String invoiceDateAsPrinted,

        @JsonPropertyDescription("Payment due date converted to yyyy-MM-dd. Null if not printed.")
        String dueDate,

        @JsonPropertyDescription("Due date exactly as printed.")
        String dueDateAsPrinted,

        @JsonPropertyDescription("ISO 4217 currency code such as GBP, EUR, USD, INR. Null if unclear.")
        String currency,

        @JsonPropertyDescription("Total before tax, plain number. Null if not printed.")
        BigDecimal subtotal,

        @JsonPropertyDescription("Total tax/VAT amount, plain number. Null if not printed.")
        BigDecimal taxAmount,

        @JsonPropertyDescription("Final amount payable, plain number. Null if not printed.")
        BigDecimal totalAmount,

        @JsonPropertyDescription("Every line item in the order printed, across all pages.")
        List<ExtractedLineItem> lineItems,

        @JsonPropertyDescription("For each header field you filled in, the exact source text from the document.")
        List<FieldEvidence> evidence,

        @JsonPropertyDescription("Anything uncertain: unreadable text, handwriting, ambiguous dates, values you were not sure about.")
        List<String> warnings
) {
}