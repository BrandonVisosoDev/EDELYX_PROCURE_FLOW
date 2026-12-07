package com.procureflow.payables.entity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.procureflow.enums.MatchStatus;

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
@Table(name = "match_results")
@NoArgsConstructor
@Getter
@Setter
public class MatchResult {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "invoice_id", nullable = false)
  private SupplierInvoice invoice;

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false)
  private MatchStatus status;

  @Column(name = "difference_amount", precision = 19, scale = 2, nullable = false)
  private BigDecimal differenceAmount;

  @Column(length = 1000, nullable = false)
  private String details;

  @Column(name = "checked_at", nullable = false)
  private LocalDateTime checkedAt;
}
