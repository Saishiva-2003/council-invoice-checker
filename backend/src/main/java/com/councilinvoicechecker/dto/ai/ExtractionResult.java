package com.councilinvoicechecker.dto.ai;

/**
 * What the extraction service returns: the parsed data plus the raw AI text
 * (stored in invoices.raw_ai_response for audit/debugging) and the model used.
 */
public record ExtractionResult(
        ExtractedInvoice data,
        String rawResponse,
        String model
) {
}