package com.councilinvoicechecker.mapper;

import com.councilinvoicechecker.dto.ai.ExtractedInvoice;
import com.councilinvoicechecker.dto.ai.ExtractedLineItem;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.LineItem;
import com.councilinvoicechecker.util.VendorNameNormalizer;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Copies the AI output onto the Invoice entity, safely:
 * - text is trimmed and cut to the column size
 * - dates that are not valid yyyy-MM-dd become null (a validation rule then reports them)
 * - amounts are rounded to the column scale; impossible values become null
 * Nothing here throws, so one bad field never loses the whole extraction.
 */
@Component
public class ExtractionMapper {

    private static final int MAX_LINE_ITEMS = 500;
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("9999999999999.99");   // DECIMAL(15,2)
    private static final BigDecimal MAX_QUANTITY = new BigDecimal("99999999999.9999"); // DECIMAL(15,4)
    private static final BigDecimal MAX_TAX_RATE = new BigDecimal("999.99");           // DECIMAL(5,2)
    private static final Pattern CURRENCY_CODE = Pattern.compile("^[A-Z]{3}$");
    private static final Map<String, String> CURRENCY_SYMBOLS = Map.of("£", "GBP", "€", "EUR", "₹", "INR");

    public void apply(ExtractedInvoice data, Invoice invoice) {
        invoice.setDocumentType(data.documentType());

        invoice.setVendorName(text(data.vendorName(), 255));
        invoice.setVendorNameNormalized(text(VendorNameNormalizer.normalize(invoice.getVendorName()), 255));
        invoice.setVendorAddress(text(data.vendorAddress(), 500));
        invoice.setVendorTaxId(text(data.vendorTaxId(), 50));
        invoice.setInvoiceNumber(text(data.invoiceNumber(), 100));
        invoice.setPoNumber(text(data.poNumber(), 100));

        invoice.setInvoiceDate(date(data.invoiceDate()));
        invoice.setDueDate(date(data.dueDate()));
        invoice.setCurrency(currency(data.currency()));

        invoice.setSubtotal(money(data.subtotal()));
        invoice.setTaxAmount(money(data.taxAmount()));
        invoice.setTotalAmount(money(data.totalAmount()));

        List<LineItem> lines = new ArrayList<>();
        List<ExtractedLineItem> source = data.lineItems() == null ? List.of() : data.lineItems();
        int lineNumber = 1;
        for (ExtractedLineItem item : source) {
            if (item == null) {
                continue;
            }
            if (lines.size() >= MAX_LINE_ITEMS) {
                break;
            }
            LineItem line = new LineItem();
            line.setLineNumber(lineNumber++);
            line.setDescription(text(item.description(), 1000));
            line.setQuantity(scaled(item.quantity(), 4, MAX_QUANTITY));
            line.setUnitPrice(scaled(item.unitPrice(), 4, MAX_QUANTITY));
            line.setTaxRate(scaled(item.taxRate(), 2, MAX_TAX_RATE));
            line.setLineTotal(money(item.lineTotal()));
            lines.add(line);
        }
        invoice.replaceLineItems(lines);
    }

    /** Trims, turns blank into null and cuts to the column length. */
    public static String text(String value, int maxLength) {
        if (value == null) {
            return null;
        }
        String trimmed = value.strip();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }

    /** "2026-04-03" -> LocalDate; anything else -> null. */
    public static LocalDate date(String iso) {
        if (iso == null || iso.isBlank()) {
            return null;
        }
        try {
            return LocalDate.parse(iso.strip());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    /** "gbp" -> "GBP", "£" -> "GBP", "$" -> null (could be USD, AUD, CAD...). */
    public static String currency(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.strip();
        if (CURRENCY_SYMBOLS.containsKey(trimmed)) {
            return CURRENCY_SYMBOLS.get(trimmed);
        }
        String upper = trimmed.toUpperCase(Locale.ROOT);
        return CURRENCY_CODE.matcher(upper).matches() ? upper : null;
    }

    public static BigDecimal money(BigDecimal value) {
        return scaled(value, 2, MAX_AMOUNT);
    }

    private static BigDecimal scaled(BigDecimal value, int scale, BigDecimal max) {
        if (value == null) {
            return null;
        }
        BigDecimal rounded = value.setScale(scale, RoundingMode.HALF_UP);
        return rounded.abs().compareTo(max) > 0 ? null : rounded;
    }
}