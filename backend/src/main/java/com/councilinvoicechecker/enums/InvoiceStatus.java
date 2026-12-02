package com.councilinvoicechecker.enums;

public enum InvoiceStatus {
	UPLOADED,            // file saved, AI not run yet
    EXTRACTION_FAILED,   // AI call failed or returned unusable data
    READY_FOR_APPROVAL,  // all checks passed (green)
    NEEDS_REVIEW,        // warnings, a human must look (amber)
    BLOCKED,             // errors, e.g. duplicate or missing total (red)
    APPROVED,
    REJECTED

}
