package com.councilinvoicechecker.dto.ai;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

import java.math.BigDecimal;

public record ExtractedLineItem(

        @JsonPropertyDescription("Item or service description exactly as printed.")
        String description,

        @JsonPropertyDescription("Quantity as a plain number. Null if not printed.")
        BigDecimal quantity,

        @JsonPropertyDescription("Price per unit as a plain number, no currency symbol. Null if not printed.")
        BigDecimal unitPrice,

        @JsonPropertyDescription("Tax/VAT rate as a percentage number, e.g. 20 for 20%. Null if not printed.")
        BigDecimal taxRate,

        @JsonPropertyDescription("Line total as printed, plain number, no currency symbol. Null if not printed.")
        BigDecimal lineTotal
) {
}