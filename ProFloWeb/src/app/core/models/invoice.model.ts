export type InvoiceStatus =
  | 'REGISTERED'
  | 'MATCHED'
  | 'MISMATCHED'
  | 'APPROVED_FOR_PAYMENT'
  | 'PAID';

export type MatchStatus = 'MATCHED' | 'MISMATCHED';
export type PaymentMethod = 'TRANSFER' | 'CHECK' | 'CASH';
export type PaymentStatus = 'REGISTERED' | 'CANCELLED';

export interface InvoiceLineRequest {
  description: string;
  quantity: number;
  unitPrice: number;
}

export interface SupplierInvoiceRequest {
  invoiceNumber: string;
  supplierId: number;
  purchaseOrderId: number;
  issueDate: string;
  dueDate: string;
  lines: InvoiceLineRequest[];
}

export interface InvoiceLineResponse extends InvoiceLineRequest {
  id: number;
  lineTotal: number;
}

export interface MatchResultResponse {
  id: number;
  status: MatchStatus;
  differenceAmount: number;
  details: string;
  checkedAt: string;
}

export interface PaymentRequest {
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  reference: string;
}

export interface PaymentResponse {
  id: number;
  invoiceId: number;
  amount: number;
  paymentDate: string;
  method: PaymentMethod;
  reference: string;
  status: PaymentStatus;
  registeredById: number;
}

export interface SupplierInvoiceResponse {
  id: number;
  invoiceNumber: string;
  supplierId: number;
  purchaseOrderId: number;
  issueDate: string;
  dueDate: string;
  totalAmount: number;
  paidAmount: number;
  outstandingAmount: number;
  status: InvoiceStatus;
  createdAt: string;
  updatedAt: string;
  lines: InvoiceLineResponse[];
  matchResults: MatchResultResponse[];
  payments: PaymentResponse[];
}
