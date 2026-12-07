import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { UserRole } from '../../../core/models/auth.model';
import {
  PurchaseOrderResponse,
} from '../../../core/models/purchase-order.model';
import { PageResponse } from '../../../core/models/page-response.model';
import { AuthService } from '../../../core/services/auth.service';
import { PurchaseOrderService } from '../../../core/services/purchase-order.service';
import { SupplierService } from '../../../core/services/supplier.service';
import { PurchaseOrdersComponent } from './purchase-orders.component';

describe('PurchaseOrdersComponent', () => {
  let fixture: ComponentFixture<PurchaseOrdersComponent>;
  let component: PurchaseOrdersComponent;
  let purchaseOrderService: {
    findAll: ReturnType<typeof vi.fn>;
    findApprovalLimits: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    reject: ReturnType<typeof vi.fn>;
  };

  const emptyOrdersPage: PageResponse<PurchaseOrderResponse> = {
    content: [],
    totalElements: 0,
    totalPages: 0,
    size: 10,
    number: 0,
    numberOfElements: 0,
    first: true,
    last: true,
    empty: true,
  };

  const orderResponse: PurchaseOrderResponse = {
    id: 21,
    number: 'PO-2026-12345678',
    supplierId: 7,
    requesterId: 3,
    departmentId: 2,
    description: 'Equipo de oficina',
    totalAmount: 25,
    status: 'DRAFT',
    createdAt: '2026-12-01T10:00:00',
    updatedAt: '2026-12-01T10:00:00',
    lines: [],
    approvalSteps: [],
  };

  beforeEach(async () => {
    purchaseOrderService = {
      findAll: vi.fn().mockReturnValue(of(emptyOrdersPage)),
      findApprovalLimits: vi.fn().mockReturnValue(of([])),
      create: vi.fn().mockReturnValue(of(orderResponse)),
      reject: vi.fn().mockReturnValue(of(orderResponse)),
    };

    await TestBed.configureTestingModule({
      imports: [PurchaseOrdersComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { role: () => 'REQUESTER' as UserRole, logout: vi.fn() },
        },
        { provide: PurchaseOrderService, useValue: purchaseOrderService },
        {
          provide: SupplierService,
          useValue: { findAll: vi.fn().mockReturnValue(of(emptyOrdersPage)) },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(PurchaseOrdersComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('calculates the estimated total from all line quantities and prices', () => {
    component.openCreateForm();
    component.lineControls()[0].patchValue({ quantity: 3, unitPrice: 12.5 });
    component.addLine();
    component.lineControls()[1].patchValue({ quantity: 2, unitPrice: 4 });

    expect(component.lineTotal(0)).toBe(37.5);
    expect(component.estimatedTotal()).toBe(45.5);
  });

  it('requires a rejection reason before calling the rejection endpoint', () => {
    component.openDetails({ ...orderResponse, status: 'PENDING_APPROVAL' });

    component.rejectSelectedOrder();

    expect(purchaseOrderService.reject).not.toHaveBeenCalled();
    expect(component.actionErrorMessage()).toContain('motivo del rechazo');
  });

  it('sends only the order request data and leaves total calculation to the server', () => {
    component.openCreateForm();
    component.orderForm.patchValue({
      supplierId: 7,
      description: '  Equipo de oficina  ',
    });
    component.lineControls()[0].patchValue({
      description: '  Silla  ',
      quantity: 2,
      unitPrice: 12.5,
    });

    component.saveOrder();

    expect(purchaseOrderService.create).toHaveBeenCalledWith({
      supplierId: 7,
      description: 'Equipo de oficina',
      lines: [{ description: 'Silla', quantity: 2, unitPrice: 12.5 }],
    });
  });
});
