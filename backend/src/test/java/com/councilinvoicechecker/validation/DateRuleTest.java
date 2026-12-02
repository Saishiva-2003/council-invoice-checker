package com.councilinvoicechecker.validation;

import com.councilinvoicechecker.config.ValidationProperties;
import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.rules.DateRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class DateRuleTest {

    // "Today" is fixed to 2 Dec 2026 so the test never changes with the real date
    private final Clock fixedClock = Clock.fixed(Instant.parse("2026-12-02T10:00:00Z"), ZoneId.of("Europe/London"));
    private final ValidationProperties props =
            new ValidationProperties(new BigDecimal("0.01"), new BigDecimal("10000"), 30, 365);
    private final DateRule rule = new DateRule(fixedClock, props);

    @Test
    void futureInvoiceDateIsError() {
        Invoice invoice = new Invoice();
        invoice.setInvoiceDate(LocalDate.of(2027, 1, 15));

        List<ValidationIssue> issues = rule.validate(new ValidationContext(invoice, null, null));

        assertThat(issues).anyMatch(i -> i.getRuleCode().equals("FUTURE_DATE"));
    }

    @Test
    void dueDateBeforeInvoiceDateIsWarning() {
        Invoice invoice = new Invoice();
        invoice.setInvoiceDate(LocalDate.of(2026, 11, 20));
        invoice.setDueDate(LocalDate.of(2026, 11, 10));

        assertThat(rule.validate(new ValidationContext(invoice, null, null)))
                .anyMatch(i -> i.getRuleCode().equals("DUE_BEFORE_INVOICE"));
    }

    @Test
    void ambiguousPrintedDateIsWarning() {
        Invoice invoice = new Invoice();
        invoice.setInvoiceDate(LocalDate.of(2026, 4, 3));

        assertThat(rule.validate(new ValidationContext(invoice, extractedWithDate("03/04/2026"), null)))
                .anyMatch(i -> i.getRuleCode().equals("AMBIGUOUS_DATE"));
    }

    @Test
    void unambiguousPrintedDateIsFine() {
        Invoice invoice = new Invoice();
        invoice.setInvoiceDate(LocalDate.of(2026, 4, 25));

        assertThat(rule.validate(new ValidationContext(invoice, extractedWithDate("25/04/2026"), null)))
                .noneMatch(i -> i.getRuleCode().equals("AMBIGUOUS_DATE"));
    }

    private ExtractedInvoice extractedWithDate(String printed) {
        return new ExtractedInvoice(null, null, null, null, null, null,
                null, printed, null, null, null, null, null, null,
                List.of(), List.of(), List.of());
    }
}