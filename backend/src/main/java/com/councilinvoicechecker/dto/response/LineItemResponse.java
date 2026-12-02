package com.councilinvoicechecker.dto.response;

import java.math.BigDecimal;

public record LineItemResponse(
        Long id,
        Integer lineNumber,
        String description,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal taxRate,
        BigDecimal lineTotal
) {
}