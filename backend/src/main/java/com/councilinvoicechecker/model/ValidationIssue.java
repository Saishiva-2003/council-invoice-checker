package com.councilinvoicechecker.model;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.councilinvoicechecker.enums.Severity;

import java.time.LocalDateTime;

@Entity
@Table(name = "validation_issues")
@Getter
@Setter
@NoArgsConstructor
public class ValidationIssue {
	 @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;

	    @ManyToOne(fetch = FetchType.LAZY, optional = false)
	    @JoinColumn(name = "invoice_id", nullable = false)
	    private Invoice invoice;

	    @Column(nullable = false, length = 50)
	    private String ruleCode;          // e.g. TOTAL_MISMATCH, DUPLICATE_INVOICE_NUMBER

	    @Enumerated(EnumType.STRING)
	    @JdbcTypeCode(SqlTypes.VARCHAR)
	    @Column(nullable = false, length = 10)
	    private Severity severity;

	    @Column(length = 50)
	    private String fieldName;         // which field to highlight in the UI, e.g. "totalAmount"

	    @Column(nullable = false, length = 1000)
	    private String message;           // plain English for the clerk

	    @CreationTimestamp
	    @Column(nullable = false, updatable = false)
	    private LocalDateTime createdAt;

	    public ValidationIssue(String ruleCode, Severity severity, String fieldName, String message) {
	        this.ruleCode = ruleCode;
	        this.severity = severity;
	        this.fieldName = fieldName;
	        this.message = message;
	    }

}
