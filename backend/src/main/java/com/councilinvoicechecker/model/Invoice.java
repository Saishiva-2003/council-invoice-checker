package com.councilinvoicechecker.model;



import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UpdateTimestamp;
import org.hibernate.type.SqlTypes;

import com.councilinvoicechecker.enums.DocumentType;
import com.councilinvoicechecker.enums.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;



@Entity
@Table(name = "invoices")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Invoice {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ----- File info -----
    @Column(nullable = false)
    private String originalFilename;

    @Column(nullable = false, length = 100)
    private String contentType;

    @Column(nullable = false)
    private Long fileSizeBytes;

    @Column(nullable = false, length = 64)
    private String fileHash;

    private Integer pageCount;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(length = 30)
    private DocumentType documentType;

    // ----- Extracted header fields -----
    private String vendorName;

    private String vendorNameNormalized;

    @Column(length = 500)
    private String vendorAddress;

    @Column(length = 50)
    private String vendorTaxId;

    @Column(length = 100)
    private String invoiceNumber;

    @Column(length = 100)
    private String poNumber;

    private LocalDate invoiceDate;

    private LocalDate dueDate;

    @Column(length = 3)
    private String currency;

    @Column(precision = 15, scale = 2)
    private BigDecimal subtotal;

    @Column(precision = 15, scale = 2)
    private BigDecimal taxAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal totalAmount;

    // ----- Processing -----
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 30)
    private InvoiceStatus status;

    @Column(length = 100)
    private String aiModel;

    @Column(columnDefinition = "json")
    private String rawAiResponse;

    @Column(columnDefinition = "TEXT")
    private String extractionError;

    // ----- Review -----
    @Column(length = 100)
    private String reviewedBy;

    private LocalDateTime reviewedAt;

    @Column(length = 1000)
    private String reviewNote;

    // ----- Technical -----
    @Version
    private Integer version;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // ----- Children -----
    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("lineNumber ASC")
    private List<LineItem> lineItems = new ArrayList<>();

    @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ValidationIssue> validationIssues = new ArrayList<>();

    // Helper methods keep both sides of the relationship in sync
    public void replaceLineItems(List<LineItem> newItems) {
        this.lineItems.clear();
        for (LineItem item : newItems) {
            item.setInvoice(this);
            this.lineItems.add(item);
        }
    }

    public void replaceValidationIssues(List<ValidationIssue> newIssues) {
        this.validationIssues.clear();
        for (ValidationIssue issue : newIssues) {
            issue.setInvoice(this);
            this.validationIssues.add(issue);
        }
    }
}
