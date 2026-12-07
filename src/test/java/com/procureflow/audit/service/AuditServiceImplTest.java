package com.procureflow.audit.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.procureflow.audit.api.AuditEventData;
import com.procureflow.audit.entity.AuditEvent;
import com.procureflow.audit.repository.AuditEventRepository;

@ExtendWith(MockitoExtension.class)
class AuditServiceImplTest {

  @Mock
  private AuditEventRepository auditEventRepository;

  @InjectMocks
  private AuditServiceImpl auditService;

  @Test
  void recordPersistsActorAndBusinessEventDetails() {
    AuditEventData data = new AuditEventData(
        "PURCHASE_ORDER", 43L, "SUBMITTED", 9L, "Purchase order submitted for approval.");
    when(auditEventRepository.save(any(AuditEvent.class)))
        .thenAnswer(invocation -> invocation.getArgument(0));

    auditService.record(data);

    ArgumentCaptor<AuditEvent> eventCaptor = ArgumentCaptor.forClass(AuditEvent.class);
    verify(auditEventRepository).save(eventCaptor.capture());
    AuditEvent event = eventCaptor.getValue();
    assertEquals(data.entityType(), event.getEntityType());
    assertEquals(data.entityId(), event.getEntityId());
    assertEquals(data.action(), event.getAction());
    assertEquals(data.userId(), event.getUserId());
    assertEquals(data.details(), event.getDetails());
    assertTrue(event.getOccurredAt().isBefore(LocalDateTime.now().plusSeconds(1)));
  }
}
