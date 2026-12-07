import type { UserRole } from './auth.model';

export type PurchaseOrderStatus =
  | 'DRAFT'
  | 'PENDING_APPROVAL'
  | 'APPROVED'
  | 'REJECTED'
  | 'CANCELLED';

export type ApprovalDecision = 'APPROVED' | 'REJECTED';
export type ApprovalRole = Extract<UserRole, 'APPROVER' | 'ADMIN'>;

export interface PurchaseOrderLineRequest {
  description: string;
  quantity: number;
  unitPrice: number;
}

export interface PurchaseOrderRequest {
  supplierId: number;
  description: string;
  lines: PurchaseOrderLineRequest[];
}

export interface PurchaseOrderLineResponse extends PurchaseOrderLineRequest {
  id: number;
  lineTotal: number;
}

export interface ApprovalStepResponse {
  id: number;
  approverId: number;
  decision: ApprovalDecision;
  comment: string | null;
  decidedAt: string;
}

export interface PurchaseOrderResponse {
  id: number;
  number: string;
  supplierId: number;
  requesterId: number;
  departmentId: number;
  description: string;
  totalAmount: number;
  status: PurchaseOrderStatus;
  createdAt: string;
  updatedAt: string;
  lines: PurchaseOrderLineResponse[];
  approvalSteps: ApprovalStepResponse[];
}

export interface ApprovalLimitResponse {
  id: number;
  role: ApprovalRole;
  maxAmount: number;
}

export interface ApprovalLimitRequest {
  maxAmount: number;
}

export interface ApprovedPurchaseOrderResponse {
  id: number;
  supplierId: number;
  totalAmount: number;
  status: 'APPROVED';
}

export interface ApprovalDecisionRequest {
  comment?: string;
}

export interface RejectionRequest {
  reason: string;
}
