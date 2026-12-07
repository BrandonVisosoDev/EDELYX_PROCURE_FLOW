package com.procureflow.audit.service;

import java.time.LocalDateTime;
import java.time.ZoneId;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.procureflow.audit.api.AuditEventData;
import com.procureflow.audit.api.AuditApi;
import com.procureflow.audit.dto.AuditEventResponse;
import com.procureflow.audit.entity.AuditEvent;
import com.procureflow.audit.repository.AuditEventRepository;

@Service
public class AuditServiceImpl implements AuditService, AuditApi {

  private static final ZoneId BUSINESS_ZONE = ZoneId.of("America/Mexico_City");

  private final AuditEventRepository auditEventRepository;

  public AuditServiceImpl(AuditEventRepository auditEventRepository) {
    this.auditEventRepository = auditEventRepository;
  }

  @Override
  @Transactional
  public void record(AuditEventData data) {
    AuditEvent event = new AuditEvent();
    event.setEntityType(data.entityType());
    event.setEntityId(data.entityId());
    event.setAction(data.action());
    event.setUserId(data.userId());
    event.setOccurredAt(LocalDateTime.now(BUSINESS_ZONE));
    event.setDetails(data.details());
    auditEventRepository.save(event);
  }

  @Override
  @Transactional(readOnly = true)
  public Page<AuditEventResponse> findAll(
      String entityType,
      Long entityId,
      Pageable pageable) {
    Page<AuditEvent> events;
    if (entityType == null) {
      events = entityId == null
          ? auditEventRepository.findAll(pageable)
          : auditEventRepository.findByEntityId(entityId, pageable);
    } else if (entityId == null) {
      events = auditEventRepository.findByEntityType(entityType, pageable);
    } else {
      events = auditEventRepository.findByEntityTypeAndEntityId(entityType, entityId, pageable);
    }
    return events.map(this::toResponse);
  }

  private AuditEventResponse toResponse(AuditEvent event) {
    return new AuditEventResponse(
        event.getId(),
        event.getEntityType(),
        event.getEntityId(),
        event.getAction(),
        event.getUserId(),
        event.getOccurredAt(),
        event.getDetails());
  }
}
