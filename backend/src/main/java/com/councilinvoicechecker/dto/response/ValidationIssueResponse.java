package com.councilinvoicechecker.dto.response;

import com.councilinvoicechecker.enums.Severity;

public record ValidationIssueResponse(
        String ruleCode,
        Severity severity,
        String fieldName,
        String message
) {
}