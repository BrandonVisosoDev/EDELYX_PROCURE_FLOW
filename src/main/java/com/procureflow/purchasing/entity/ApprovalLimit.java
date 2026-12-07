package com.procureflow.purchasing.entity;

import java.math.BigDecimal;

import com.procureflow.enums.Role;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "approval_limits")
@NoArgsConstructor
@Getter
@Setter
public class ApprovalLimit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(length = 20, nullable = false, unique = true)
  private Role role;

  @Column(name = "max_amount", precision = 19, scale = 2, nullable = false)
  private BigDecimal maxAmount;
}
