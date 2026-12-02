package com.councilinvoicechecker.validation;

import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.util.PdfInfo;

import java.util.List;

/**
 * Everything a rule may look at.
 *
 * @param invoice   the saved invoice (current values, including clerk edits)
 * @param extracted the AI output (may be null, e.g. when re-validating without it)
 * @param pdfInfo   PDF text and page count (null for images)
 */
public record ValidationContext(Invoice invoice, ExtractedInvoice extracted, PdfInfo pdfInfo) {

    public boolean hasTextLayer() {
        return pdfInfo != null && pdfInfo.hasTextLayer();
    }

    public List<String> aiWarnings() {
        if (extracted == null || extracted.warnings() == null) {
            return List.of();
        }
        return extracted.warnings();
    }
}