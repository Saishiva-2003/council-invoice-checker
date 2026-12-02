package com.councilinvoicechecker.validation;



import java.util.List;

import com.councilinvoicechecker.model.ValidationIssue;

public interface ValidationRule {

    /** Returns the problems found (empty list = this rule is happy). Must not save anything. */
    List<ValidationIssue> validate(ValidationContext context);
}