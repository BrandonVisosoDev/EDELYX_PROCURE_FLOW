package com.procureflow.audit.api;

public interface AuditApi {

  void record(AuditEventData event);
}
