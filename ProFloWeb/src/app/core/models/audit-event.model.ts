export interface AuditEventResponse {
  id: number;
  entityType: string;
  entityId: number;
  action: string;
  userId: number;
  occurredAt: string;
  details: string;
}
