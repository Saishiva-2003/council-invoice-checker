package com.councilinvoicechecker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.math.BigDecimal;

@ConfigurationProperties(prefix = "invoice.validation")
public record ValidationProperties(
        @DefaultValue("0.01")  BigDecimal amountTolerance,     // rounding allowance for money checks
        @DefaultValue("10000") BigDecimal highValueThreshold,  // above this, always ask for a human check
        @DefaultValue("30")    int duplicateWindowDays,        // "same vendor + same amount" window
        @DefaultValue("365")   int maxInvoiceAgeDays           // older than this = warning
) {
}