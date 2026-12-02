package com.councilinvoicechecker.dto.response;

import com.councilinvoicechecker.enums.AuditEventType;

import java.time.LocalDateTime;

public record AuditEventResponse(
        Long id,
        AuditEventType eventType,
        String fieldName,
        String oldValue,
        String newValue,
        String actor,
        String note,
        LocalDateTime createdAt
) {
}