package com.procureflow.audit.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.procureflow.audit.entity.AuditEvent;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

  Page<AuditEvent> findByEntityType(String entityType, Pageable pageable);

  Page<AuditEvent> findByEntityId(Long entityId, Pageable pageable);

  Page<AuditEvent> findByEntityTypeAndEntityId(
      String entityType,
      Long entityId,
      Pageable pageable);
}
