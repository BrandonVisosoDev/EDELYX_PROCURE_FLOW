package com.procureflow.audit.dto;

import java.time.LocalDateTime;

public record AuditEventResponse(
    Long id,
    String entityType,
    Long entityId,
    String action,
    Long userId,
    LocalDateTime occurredAt,
    String details) {
}
