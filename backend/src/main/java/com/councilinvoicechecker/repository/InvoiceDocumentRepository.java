package com.councilinvoicechecker.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.councilinvoicechecker.model.InvoiceDocument;

public interface InvoiceDocumentRepository extends JpaRepository<InvoiceDocument, Long> {
	
	Optional<InvoiceDocument> findByInvoiceId(Long invoiceId);

}
