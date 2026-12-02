package com.councilinvoicechecker.dto.response;

import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record InvoiceDetailResponse(
        Long id,
        Integer version,

        // file
        String originalFilename,
        String contentType,
        Long fileSizeBytes,
        Integer pageCount,
        DocumentType documentType,

        // extracted fields
        String vendorName,
        String vendorAddress,
        String vendorTaxId,
        String invoiceNumber,
        String poNumber,
        LocalDate invoiceDate,
        LocalDate dueDate,
        String currency,
        BigDecimal subtotal,
        BigDecimal taxAmount,
        BigDecimal totalAmount,
        List<LineItemResponse> lineItems,

        // status
        InvoiceStatus status,
        boolean approvable,                    // frontend enables "Approve" only when true
        List<ValidationIssueResponse> issues,  // errors first, then warnings, then info
        String aiModel,
        String extractionError,

        // review
        String reviewedBy,
        LocalDateTime reviewedAt,
        String reviewNote,

        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
}