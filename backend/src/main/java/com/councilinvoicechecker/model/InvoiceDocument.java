package com.councilinvoicechecker.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "invoice_documents")
@Getter
@Setter
@NoArgsConstructor

public class InvoiceDocument {
	 @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;

	    @OneToOne(fetch = FetchType.LAZY, optional = false)
	    @JoinColumn(name = "invoice_id", nullable = false, unique = true)
	    private Invoice invoice;

	    @Lob
	    @Column(nullable = false, columnDefinition = "LONGBLOB")
	    private byte[] content;

	    @CreationTimestamp
	    @Column(nullable = false, updatable = false)
	    private LocalDateTime createdAt;
	

}
