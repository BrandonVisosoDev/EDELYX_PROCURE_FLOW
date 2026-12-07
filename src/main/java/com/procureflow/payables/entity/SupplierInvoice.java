package com.procureflow.payables.entity;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import com.procureflow.enums.InvoiceStatus;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "supplier_invoices", uniqueConstraints = {
    @UniqueConstraint(name = "uk_invoice_supplier_number", columnNames = { "supplier_id", "invoice_number" }),
    @UniqueConstraint(name = "uk_invoice_purchase_order", columnNames = "purchase_order_id")
})
@NoArgsConstructor
@Getter
@Setter
public class SupplierInvoice {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "invoice_number", length = 100, nullable = false)
  private String invoiceNumber;

  @Column(name = "supplier_id", nullable = false)
  private Long supplierId;

  @Column(name = "purchase_order_id", nullable = false)
  private Long purchaseOrderId;

  @Column(name = "issue_date", nullable = false)
  private LocalDate issueDate;

  @Column(name = "due_date", nullable = false)
  private LocalDate dueDate;

  @Column(name = "total_amount", precision = 19, scale = 2, nullable = false)
  private BigDecimal totalAmount;

  @Enumerated(EnumType.STRING)
  @Column(length = 30, nullable = false)
  private InvoiceStatus status;

  @Column(name = "created_at", nullable = false)
  private LocalDateTime createdAt;

  @Column(name = "updated_at", nullable = false)
  private LocalDateTime updatedAt;

  @OneToMany(mappedBy = "invoice", cascade = CascadeType.ALL, orphanRemoval = true)
  private List<InvoiceLine> lines = new ArrayList<>();

  @OneToMany(mappedBy = "invoice")
  private List<MatchResult> matchResults = new ArrayList<>();

  @OneToMany(mappedBy = "invoice")
  private List<Payment> payments = new ArrayList<>();
}
