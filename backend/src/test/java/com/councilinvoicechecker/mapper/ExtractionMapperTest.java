package com.councilinvoicechecker.mapper;

import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.dto.ai.ExtractedLineItem;
import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.model.Invoice;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.*;

class ExtractionMapperTest {

    private final ExtractionMapper mapper = new ExtractionMapper();

    @Test
    void copiesFieldsAndNumbersLines() {
        ExtractedInvoice data = new ExtractedInvoice(
                DocumentType.INVOICE, "  ACME Ltd.  ", null, "GB123456789", "INV-001", null,
                "2026-11-20", "20/11/2026", "2026-12-20", "20/12/2026", "gbp",
                new BigDecimal("100"), new BigDecimal("20"), new BigDecimal("120.005"),
                List.of(new ExtractedLineItem("Paper", new BigDecimal("2"), new BigDecimal("50"), new BigDecimal("20"), new BigDecimal("100")),
                        new ExtractedLineItem("Pens", null, null, null, null)),
                List.of(), List.of());

        Invoice invoice = new Invoice();
        mapper.apply(data, invoice);

        assertThat(invoice.getVendorName()).isEqualTo("ACME Ltd.");
        assertThat(invoice.getVendorNameNormalized()).isEqualTo("acme");
        assertThat(invoice.getInvoiceDate()).isEqualTo(LocalDate.of(2026, 11, 20));
        assertThat(invoice.getCurrency()).isEqualTo("GBP");
        assertThat(invoice.getTotalAmount()).isEqualTo(new BigDecimal("120.01"));
        assertThat(invoice.getLineItems()).hasSize(2);
        assertThat(invoice.getLineItems().get(1).getLineNumber()).isEqualTo(2);
    }

    @Test
    void badDateBecomesNull() {
        assertThat(ExtractionMapper.date("31/02/2026")).isNull();
        assertThat(ExtractionMapper.date("2026-02-31")).isNull();
        assertThat(ExtractionMapper.date("2026-02-28")).isEqualTo(LocalDate.of(2026, 2, 28));
    }

    @Test
    void currencySymbolsAndCodes() {
        assertThat(ExtractionMapper.currency("£")).isEqualTo("GBP");
        assertThat(ExtractionMapper.currency("eur")).isEqualTo("EUR");
        assertThat(ExtractionMapper.currency("$")).isNull();
        assertThat(ExtractionMapper.currency("pounds")).isNull();
    }

    @Test
    void impossibleAmountBecomesNull() {
        assertThat(ExtractionMapper.money(new BigDecimal("99999999999999999"))).isNull();
    }
}