package com.councilinvoicechecker.validation;

import com.councilinvoicechecker.enums.Severity;
import com.councilinvoicechecker.model.ValidationIssue;

public final class Issues {

    private Issues() {
    }

    public static ValidationIssue error(String code, String field, String message) {
        return new ValidationIssue(code, Severity.ERROR, field, message);
    }

    public static ValidationIssue warning(String code, String field, String message) {
        return new ValidationIssue(code, Severity.WARNING, field, message);
    }

    public static ValidationIssue info(String code, String field, String message) {
        return new ValidationIssue(code, Severity.INFO, field, message);
    }
}