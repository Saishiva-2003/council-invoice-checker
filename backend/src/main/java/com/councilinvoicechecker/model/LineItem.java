package com.councilinvoicechecker.model;


import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "line_items")
@Getter
@Setter
@NoArgsConstructor

public class LineItem {
	
	 @Id
	    @GeneratedValue(strategy = GenerationType.IDENTITY)
	    private Long id;

	    @ManyToOne(fetch = FetchType.LAZY, optional = false)
	    @JoinColumn(name = "invoice_id", nullable = false)
	    private Invoice invoice;

	    @Column(nullable = false)
	    private Integer lineNumber;

	    @Column(length = 1000)
	    private String description;

	    @Column(precision = 15, scale = 4)
	    private BigDecimal quantity;

	    @Column(precision = 15, scale = 4)
	    private BigDecimal unitPrice;

	    @Column(precision = 5, scale = 2)
	    private BigDecimal taxRate;

	    @Column(precision = 15, scale = 2)
	    private BigDecimal lineTotal;

}
