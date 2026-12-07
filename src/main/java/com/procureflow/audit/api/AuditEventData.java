package com.procureflow.audit.api;

public record AuditEventData(
    String entityType,
    Long entityId,
    String action,
    Long userId,
    String details) {
}
