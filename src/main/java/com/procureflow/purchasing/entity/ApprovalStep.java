package com.procureflow.purchasing.entity;

import java.time.LocalDateTime;

import com.procureflow.enums.ApprovalDecision;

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
@Table(name = "approval_steps")
@NoArgsConstructor
@Getter
@Setter
public class ApprovalStep {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "purchase_order_id", nullable = false)
  private PurchaseOrder purchaseOrder;

  @Column(name = "approver_id", nullable = false)
  private Long approverId;

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false)
  private ApprovalDecision decision;

  @Column(length = 1000)
  private String comment;

  @Column(name = "decided_at", nullable = false)
  private LocalDateTime decidedAt;
}
