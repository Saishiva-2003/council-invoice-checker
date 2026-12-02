package com.councilinvoicechecker.ai;

import com.councilinvoicechecker.dto.ai.ExtractionResult;

public interface InvoiceExtractionService {

    /**
     * Reads an invoice file (PDF or image) and returns the extracted data.
     *
     * @throws com.councilinvoicechecker.exception.AiExtractionException if the AI fails
     */
    ExtractionResult extract(byte[] fileBytes, String contentType);
}