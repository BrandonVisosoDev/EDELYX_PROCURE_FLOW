package com.procureflow.audit.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import com.procureflow.audit.api.AuditEventData;
import com.procureflow.audit.dto.AuditEventResponse;

public interface AuditService {

  void record(AuditEventData event);

  Page<AuditEventResponse> findAll(String entityType, Long entityId, Pageable pageable);
}
