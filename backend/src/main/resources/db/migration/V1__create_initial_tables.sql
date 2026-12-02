-- =====================================================================
-- V1: Initial schema for the Council Invoice Checker
-- Location: backend/src/main/resources/db/migration/V1__create_initial_tables.sql
-- Flyway runs this once, automatically, when the application starts.
-- NEVER edit this file after it has run; create V2__..., V3__... instead.
-- =====================================================================

-- One row per uploaded invoice: file info, extracted header fields and status
CREATE TABLE invoices (
    id                      BIGINT AUTO_INCREMENT PRIMARY KEY,

    -- File info
    original_filename       VARCHAR(255)  NOT NULL,
    content_type            VARCHAR(100)  NOT NULL,
    file_size_bytes         BIGINT        NOT NULL,
    file_hash               VARCHAR(64)   NOT NULL,
    page_count              INT           NULL,
    document_type           VARCHAR(30)   NULL,

    -- Extracted header fields
    vendor_name             VARCHAR(255)  NULL,
    vendor_name_normalized  VARCHAR(255)  NULL,
    vendor_address          VARCHAR(500)  NULL,
    vendor_tax_id           VARCHAR(50)   NULL,
    invoice_number          VARCHAR(100)  NULL,
    po_number               VARCHAR(100)  NULL,
    invoice_date            DATE          NULL,
    due_date                DATE          NULL,
    currency                VARCHAR(3)    NULL,
    subtotal                DECIMAL(15,2) NULL,
    tax_amount              DECIMAL(15,2) NULL,
    total_amount            DECIMAL(15,2) NULL,

    -- Processing
    status                  VARCHAR(30)   NOT NULL,
    ai_model                VARCHAR(100)  NULL,
    raw_ai_response         JSON          NULL,
    extraction_error        TEXT          NULL,

    -- Review
    reviewed_by             VARCHAR(100)  NULL,
    reviewed_at             DATETIME(6)   NULL,
    review_note             VARCHAR(1000) NULL,

    -- Technical
    version                 INT           NOT NULL DEFAULT 0,
    created_at              DATETIME(6)   NOT NULL,
    updated_at              DATETIME(6)   NOT NULL,

    INDEX idx_invoices_file_hash     (file_hash),
    INDEX idx_invoices_vendor_number (vendor_name_normalized, invoice_number),
    INDEX idx_invoices_status        (status),
    INDEX idx_invoices_created_at    (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- The original uploaded file (kept separate so invoice lists load fast)
CREATE TABLE invoice_documents (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT      NOT NULL,
    content     LONGBLOB    NOT NULL,
    created_at  DATETIME(6) NOT NULL,
    CONSTRAINT uk_invoice_documents_invoice UNIQUE (invoice_id),
    CONSTRAINT fk_invoice_documents_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Line items of each invoice
CREATE TABLE line_items (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id   BIGINT        NOT NULL,
    line_number  INT           NOT NULL,
    description  VARCHAR(1000) NULL,
    quantity     DECIMAL(15,4) NULL,
    unit_price   DECIMAL(15,4) NULL,
    tax_rate     DECIMAL(5,2)  NULL,
    line_total   DECIMAL(15,2) NULL,
    CONSTRAINT fk_line_items_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Problems found by the validation rules (shown to the clerk)
CREATE TABLE validation_issues (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT        NOT NULL,
    rule_code   VARCHAR(50)   NOT NULL,
    severity    VARCHAR(10)   NOT NULL,
    field_name  VARCHAR(50)   NULL,
    message     VARCHAR(1000) NOT NULL,
    created_at  DATETIME(6)   NOT NULL,
    CONSTRAINT fk_validation_issues_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;


-- Audit trail: who did what, when (never deleted, so no cascade)
CREATE TABLE audit_events (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    invoice_id  BIGINT        NOT NULL,
    event_type  VARCHAR(40)   NOT NULL,
    field_name  VARCHAR(50)   NULL,
    old_value   TEXT          NULL,
    new_value   TEXT          NULL,
    actor       VARCHAR(100)  NOT NULL,
    note        VARCHAR(1000) NULL,
    created_at  DATETIME(6)   NOT NULL,
    CONSTRAINT fk_audit_events_invoice FOREIGN KEY (invoice_id) REFERENCES invoices (id),
    INDEX idx_audit_events_invoice_created (invoice_id, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;