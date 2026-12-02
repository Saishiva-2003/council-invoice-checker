package com.councilinvoicechecker.validation;


import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.enums.Severity;
import com.councilinvoicechecker.model.ValidationIssue;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class InvoiceValidator {

    private final List<ValidationRule> rules;   // Spring injects every @Component that implements ValidationRule

    public ValidationOutcome validate(ValidationContext context) {
        List<ValidationIssue> issues = new ArrayList<>();

        for (ValidationRule rule : rules) {
            try {
                issues.addAll(rule.validate(context));
            } catch (Exception ex) {
                // A bug in one rule must never let an invoice through unchecked
                log.error("Validation rule {} failed", rule.getClass().getSimpleName(), ex);
                issues.add(Issues.warning("RULE_FAILED", null,
                        "Automatic check '" + rule.getClass().getSimpleName()
                                + "' could not run. Please review this invoice manually."));
            }
        }

        return new ValidationOutcome(issues, decideStatus(issues));
    }

    static InvoiceStatus decideStatus(List<ValidationIssue> issues) {
        boolean hasError = issues.stream().anyMatch(i -> i.getSeverity() == Severity.ERROR);
        if (hasError) {
            return InvoiceStatus.BLOCKED;
        }
        boolean hasWarning = issues.stream().anyMatch(i -> i.getSeverity() == Severity.WARNING);
        return hasWarning ? InvoiceStatus.NEEDS_REVIEW : InvoiceStatus.READY_FOR_APPROVAL;
    }
}