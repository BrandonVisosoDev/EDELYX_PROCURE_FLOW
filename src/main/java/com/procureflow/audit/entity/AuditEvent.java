package com.procureflow.audit.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "audit_events", indexes = {
    @Index(name = "idx_audit_entity", columnList = "entity_type, entity_id, occurred_at"),
    @Index(name = "idx_audit_occurred", columnList = "occurred_at")
})
@NoArgsConstructor
@Getter
@Setter
public class AuditEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "entity_type", length = 50, nullable = false)
  private String entityType;

  @Column(name = "entity_id", nullable = false)
  private Long entityId;

  @Column(length = 80, nullable = false)
  private String action;

  @Column(name = "user_id", nullable = false)
  private Long userId;

  @Column(name = "occurred_at", nullable = false)
  private LocalDateTime occurredAt;

  @Column(length = 1000, nullable = false)
  private String details;
}
