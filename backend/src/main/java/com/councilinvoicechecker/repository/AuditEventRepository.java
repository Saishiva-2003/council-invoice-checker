package com.councilinvoicechecker.repository;

import com.councilinvoicechecker.model.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    // Audit trail for one invoice, oldest first
    List<AuditEvent> findByInvoiceIdOrderByCreatedAtAsc(Long invoiceId);
}