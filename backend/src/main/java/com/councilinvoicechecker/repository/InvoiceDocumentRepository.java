package com.councilinvoicechecker.repository;

import com.councilinvoicechecker.model.InvoiceDocument;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvoiceDocumentRepository extends JpaRepository<InvoiceDocument, Long> {

    // The stored PDF/image for one invoice
    Optional<InvoiceDocument> findByInvoiceId(Long invoiceId);
}