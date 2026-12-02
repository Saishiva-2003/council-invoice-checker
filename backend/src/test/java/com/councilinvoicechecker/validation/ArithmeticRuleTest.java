package com.councilinvoicechecker.validation;

import com.councilinvoicechecker.config.ValidationProperties;

import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.enums.Severity;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.LineItem;
import com.councilinvoicechecker.model.ValidationIssue;
import com.councilinvoicechecker.validation.rules.ArithmeticRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import static org.assertj.core.api.Assertions.*;

class ArithmeticRuleTest {

    private final ValidationProperties props =
            new ValidationProperties(new BigDecimal("0.01"), new BigDecimal("10000"), 30, 365);
    private final ArithmeticRule rule = new ArithmeticRule(props);

    @Test
    void noIssuesWhenEverythingAddsUp() {
        Invoice invoice = invoice("100.00", "20.00", "120.00");
        invoice.replaceLineItems(List.of(line(1, "2", "50.00", "100.00")));

        assertThat(rule.validate(new ValidationContext(invoice, null, null))).isEmpty();
    }

    @Test
    void errorWhenSubtotalPlusTaxIsNotTotal() {
        Invoice invoice = invoice("100.00", "20.00", "130.00");
        invoice.replaceLineItems(List.of(line(1, "2", "50.00", "100.00")));

        List<ValidationIssue> issues = rule.validate(new ValidationContext(invoice, null, null));

        assertThat(issues).anyMatch(i -> i.getRuleCode().equals("TOTAL_MISMATCH") && i.getSeverity() == Severity.ERROR);
    }

    @Test
    void warningWhenLineMathIsWrong() {
        Invoice invoice = invoice("90.00", "18.00", "108.00");
        invoice.replaceLineItems(List.of(line(1, "2", "50.00", "90.00")));

        List<ValidationIssue> issues = rule.validate(new ValidationContext(invoice, null, null));

        assertThat(issues).anyMatch(i -> i.getRuleCode().equals("LINE_MISMATCH") && i.getSeverity() == Severity.WARNING);
    }

    @Test
    void acceptsPennyRounding() {
        Invoice invoice = invoice("33.33", "6.67", "40.01");   // off by 0.01
        assertThat(rule.validate(new ValidationContext(invoice, null, null)))
                .noneMatch(i -> i.getRuleCode().equals("TOTAL_MISMATCH"));
    }

    private Invoice invoice(String subtotal, String tax, String total) {
        Invoice invoice = new Invoice();
        invoice.setDocumentType(DocumentType.INVOICE);
        invoice.setSubtotal(new BigDecimal(subtotal));
        invoice.setTaxAmount(new BigDecimal(tax));
        invoice.setTotalAmount(new BigDecimal(total));
        return invoice;
    }

    private LineItem line(int number, String qty, String price, String total) {
        LineItem line = new LineItem();
        line.setLineNumber(number);
        line.setQuantity(new BigDecimal(qty));
        line.setUnitPrice(new BigDecimal(price));
        line.setLineTotal(new BigDecimal(total));
        return line;
    }
}