package com.councilinvoicechecker.mapper;

import com.councilinvoicechecker.dto.response.*;
import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.model.AuditEvent;
import com.councilinvoicechecker.model.Invoice;
import com.councilinvoicechecker.model.LineItem;
import com.councilinvoicechecker.model.ValidationIssue;

import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Set;

@Component
public class InvoiceMapper {

    // A clerk may approve green invoices, and amber ones after looking at them.
    // BLOCKED must be fixed first; APPROVED/REJECTED are final.
    private static final Set<InvoiceStatus> APPROVABLE =
            Set.of(InvoiceStatus.READY_FOR_APPROVAL, InvoiceStatus.NEEDS_REVIEW);

    public InvoiceSummaryResponse toSummary(Invoice invoice) {
        return new InvoiceSummaryResponse(
                invoice.getId(),
                invoice.getOriginalFilename(),
                invoice.getVendorName(),
                invoice.getInvoiceNumber(),
                invoice.getInvoiceDate(),
                invoice.getCurrency(),
                invoice.getTotalAmount(),
                invoice.getStatus(),
                invoice.getCreatedAt());
    }

    public InvoiceDetailResponse toDetail(Invoice invoice) {
        List<LineItemResponse> lineItems = invoice.getLineItems().stream()
                .map(this::toLineItem)
                .toList();

        List<ValidationIssueResponse> issues = invoice.getValidationIssues().stream()
                .sorted(Comparator.comparing(ValidationIssue::getSeverity).reversed()) // ERROR first
                .map(this::toIssue)
                .toList();

        return new InvoiceDetailResponse(
                invoice.getId(),
                invoice.getVersion(),
                invoice.getOriginalFilename(),
                invoice.getContentType(),
                invoice.getFileSizeBytes(),
                invoice.getPageCount(),
                invoice.getDocumentType(),
                invoice.getVendorName(),
                invoice.getVendorAddress(),
                invoice.getVendorTaxId(),
                invoice.getInvoiceNumber(),
                invoice.getPoNumber(),
                invoice.getInvoiceDate(),
                invoice.getDueDate(),
                invoice.getCurrency(),
                invoice.getSubtotal(),
                invoice.getTaxAmount(),
                invoice.getTotalAmount(),
                lineItems,
                invoice.getStatus(),
                APPROVABLE.contains(invoice.getStatus()),
                issues,
                invoice.getAiModel(),
                invoice.getExtractionError(),
                invoice.getReviewedBy(),
                invoice.getReviewedAt(),
                invoice.getReviewNote(),
                invoice.getCreatedAt(),
                invoice.getUpdatedAt());
    }

    public LineItemResponse toLineItem(LineItem item) {
        return new LineItemResponse(
                item.getId(),
                item.getLineNumber(),
                item.getDescription(),
                item.getQuantity(),
                item.getUnitPrice(),
                item.getTaxRate(),
                item.getLineTotal());
    }

    public ValidationIssueResponse toIssue(ValidationIssue issue) {
        return new ValidationIssueResponse(
                issue.getRuleCode(),
                issue.getSeverity(),
                issue.getFieldName(),
                issue.getMessage());
    }

    public AuditEventResponse toAudit(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getEventType(),
                event.getFieldName(),
                event.getOldValue(),
                event.getNewValue(),
                event.getActor(),
                event.getNote(),
                event.getCreatedAt());
    }
}