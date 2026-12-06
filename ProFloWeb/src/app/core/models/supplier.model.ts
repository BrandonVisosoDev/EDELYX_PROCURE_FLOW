export type SupplierStatus = 'ACTIVE' | 'INACTIVE';

export interface SupplierResponse {
  id: number;
  name: string;
  taxId: string;
  email: string;
  phone: string | null;
  paymentTermsDays: number;
  status: SupplierStatus;
  createdAt: string;
  updatedAt: string;
}

export interface SupplierRequest {
  name: string;
  taxId: string;
  email: string;
  phone?: string | null;
  paymentTermsDays: number;
}
