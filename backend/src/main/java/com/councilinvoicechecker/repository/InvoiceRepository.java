package com.councilinvoicechecker.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.councilinvoicechecker.enums.InvoiceStatus;
import com.councilinvoicechecker.model.Invoice;

public interface InvoiceRepository extends JpaRepository<Invoice, Long>{
	
    // Duplicate check 1: exact same file uploaded before
    List<Invoice> findByFileHashAndIdNot(String fileHash, Long id);

    // Duplicate check 2: same vendor + same invoice number
    List<Invoice> findByVendorNameNormalizedAndInvoiceNumberIgnoreCaseAndIdNot(
            String vendorNameNormalized, String invoiceNumber, Long id);

    // Duplicate check 3: same vendor + same amount within a date window (possible re-issued invoice)
    List<Invoice> findByVendorNameNormalizedAndTotalAmountAndInvoiceDateBetweenAndIdNot(
            String vendorNameNormalized, BigDecimal totalAmount,
            LocalDate from, LocalDate to, Long id);

    // List screen
    Page<Invoice> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<Invoice> findByStatusOrderByCreatedAtDesc(InvoiceStatus status, Pageable pageable);

}
