package com.councilinvoicechecker.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record LineItemRequest(

        @Size(max = 1000, message = "Description must be at most 1000 characters")
        String description,

        @Digits(integer = 11, fraction = 4, message = "Quantity has too many digits")
        BigDecimal quantity,

        @Digits(integer = 11, fraction = 4, message = "Unit price has too many digits")
        BigDecimal unitPrice,

        @DecimalMin(value = "0", message = "Tax rate cannot be negative")
        @DecimalMax(value = "100", message = "Tax rate cannot be more than 100")
        @Digits(integer = 3, fraction = 2, message = "Tax rate has too many digits")
        BigDecimal taxRate,

        @Digits(integer = 13, fraction = 2, message = "Line total must have at most 2 decimal places")
        BigDecimal lineTotal
) {
}