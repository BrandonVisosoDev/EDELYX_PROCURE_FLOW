package com.procureflow.payables.entity;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.procureflow.enums.PaymentMethod;
import com.procureflow.enums.PaymentStatus;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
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
@Table(name = "payments")
@NoArgsConstructor
@Getter
@Setter
public class Payment {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "invoice_id", nullable = false)
  private SupplierInvoice invoice;

  @Column(precision = 19, scale = 2, nullable = false)
  private BigDecimal amount;

  @Column(name = "payment_date", nullable = false)
  private LocalDate paymentDate;

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false)
  private PaymentMethod method;

  @Column(length = 100, nullable = false)
  private String reference;

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false)
  private PaymentStatus status;

  @Column(name = "registered_by_id", nullable = false)
  private Long registeredById;
}
