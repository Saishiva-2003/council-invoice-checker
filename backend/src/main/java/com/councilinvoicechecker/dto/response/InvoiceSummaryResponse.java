package com.councilinvoicechecker.dto.response;

import com.councilinvoicechecker.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record InvoiceSummaryResponse(
        Long id,
        String originalFilename,
        String vendorName,
        String invoiceNumber,
        LocalDate invoiceDate,
        String currency,
        BigDecimal totalAmount,
        InvoiceStatus status,
        LocalDateTime createdAt
) {
}