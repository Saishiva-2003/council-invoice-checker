package com.councilinvoicechecker.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record UpdateInvoiceRequest(

        @NotNull(message = "Version is required")
        Integer version,

        @NotBlank(message = "Your name is required")
        @Size(max = 100)
        String actor,

        @Size(max = 255) String vendorName,
        @Size(max = 500) String vendorAddress,
        @Size(max = 50)  String vendorTaxId,
        @Size(max = 100) String invoiceNumber,
        @Size(max = 100) String poNumber,

        LocalDate invoiceDate,
        LocalDate dueDate,

        @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter code like GBP")
        String currency,

        @Digits(integer = 13, fraction = 2) BigDecimal subtotal,
        @Digits(integer = 13, fraction = 2) BigDecimal taxAmount,
        @Digits(integer = 13, fraction = 2) BigDecimal totalAmount,

        @Valid
        @Size(max = 500, message = "Too many line items")
        List<LineItemRequest> lineItems,

        @Size(max = 1000) String note
) {
}