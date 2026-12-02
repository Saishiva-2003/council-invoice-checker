package com.councilinvoicechecker.validation.rules;

import com.councilinvoicechecker.config.ValidationProperties;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.util.MoneyUtil;
import com.councilinvoicechecker.validation.ValidationContext;
import com.councilinvoicechecker.validation.ValidationRule;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

import static com.councilinvoicechecker.validation.Issues.warning;

@Component
@RequiredArgsConstructor
public class HighValueRule implements ValidationRule {

    private final ValidationProperties properties;

    @Override
    public List<ValidationIssue> validate(ValidationContext context) {
        BigDecimal total = context.invoice().getTotalAmount();
        if (total != null && total.abs().compareTo(properties.highValueThreshold()) >= 0) {
            return List.of(warning("HIGH_VALUE", "totalAmount",
                    "High-value invoice (" + MoneyUtil.format(total) + "). A careful check is required before approval."));
        }
        return List.of();
    }
}