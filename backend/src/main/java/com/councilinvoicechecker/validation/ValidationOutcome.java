package com.councilinvoicechecker.validation;

import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.model.ValidationIssue;

import java.util.List;

public record ValidationOutcome(List<ValidationIssue> issues, InvoiceStatus status) {
}