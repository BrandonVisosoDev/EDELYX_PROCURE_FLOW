package com.procureflow.payables.entity;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "invoice_lines")
@NoArgsConstructor
@Getter
@Setter
public class InvoiceLine {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "invoice_id", nullable = false)
  private SupplierInvoice invoice;

  @Column(length = 255, nullable = false)
  private String description;

  @Column(nullable = false)
  private Integer quantity;

  @Column(name = "unit_price", precision = 19, scale = 2, nullable = false)
  private BigDecimal unitPrice;

  @Column(name = "line_total", precision = 19, scale = 2, nullable = false)
  private BigDecimal lineTotal;
}
