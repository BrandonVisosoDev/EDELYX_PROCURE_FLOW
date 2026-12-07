import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { beforeEach, describe, expect, it, vi } from 'vitest';

import { UserRole } from '../../../core/models/auth.model';
import { SupplierInvoiceResponse } from '../../../core/models/invoice.model';
import { PageResponse } from '../../../core/models/page-response.model';
import { AuthService } from '../../../core/services/auth.service';
import { InvoiceService } from '../../../core/services/invoice.service';
import { PurchaseOrderService } from '../../../core/services/purchase-order.service';
import { SupplierService } from '../../../core/services/supplier.service';
import { InvoicesComponent } from './invoices.component';

describe('InvoicesComponent', () => {
  let fixture: ComponentFixture<InvoicesComponent>;
  let component: InvoicesComponent;
  let invoiceService: {
    findAll: ReturnType<typeof vi.fn>;
    create: ReturnType<typeof vi.fn>;
    registerPayment: ReturnType<typeof vi.fn>;
  };

  const emptyPage: PageResponse<SupplierInvoiceResponse> = {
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

  const invoiceResponse: SupplierInvoiceResponse = {
    id: 8,
    invoiceNumber: 'INV-8',
    supplierId: 5,
    purchaseOrderId: 7,
    issueDate: '2026-12-01',
    dueDate: '2026-12-30',
    totalAmount: 25,
    paidAmount: 0,
    outstandingAmount: 25,
    status: 'REGISTERED',
    createdAt: '2026-12-01T10:00:00',
    updatedAt: '2026-12-01T10:00:00',
    lines: [],
    matchResults: [],
    payments: [],
  };

  beforeEach(async () => {
    invoiceService = {
      findAll: vi.fn().mockReturnValue(of(emptyPage)),
      create: vi.fn().mockReturnValue(of(invoiceResponse)),
      registerPayment: vi.fn().mockReturnValue(of({})),
    };

    await TestBed.configureTestingModule({
      imports: [InvoicesComponent],
      providers: [
        provideRouter([]),
        {
          provide: AuthService,
          useValue: { role: () => 'TREASURY' as UserRole, logout: vi.fn() },
        },
        { provide: InvoiceService, useValue: invoiceService },
        {
          provide: PurchaseOrderService,
          useValue: {
            findApproved: vi.fn().mockReturnValue(of(emptyPage)),
          },
        },
        {
          provide: SupplierService,
          useValue: {
            findAll: vi.fn().mockReturnValue(of(emptyPage)),
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(InvoicesComponent);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('calculates estimated invoice totals from line quantities and prices', () => {
    component.openCreateForm();
    component.lineControls()[0].patchValue({
      description: 'Servicio',
      quantity: 3,
      unitPrice: 12.5,
    });

    expect(component.estimatedTotal()).toBe(37.5);
  });

  it('does not save an invoice with a due date before its issue date', () => {
    component.openCreateForm();
    component.invoiceForm.patchValue({
      invoiceNumber: 'INV-8',
      purchaseOrderId: 7,
      supplierId: 5,
      issueDate: '2026-12-15',
      dueDate: '2026-12-10',
    });
    component.lineControls()[0].patchValue({
      description: 'Servicio',
      quantity: 1,
      unitPrice: 25,
    });

    component.saveInvoice();

    expect(invoiceService.create).not.toHaveBeenCalled();
    expect(component.editorErrorMessage()).toContain('vencimiento');
  });

  it('sends invoice lines without a client-calculated total', () => {
    component.openCreateForm();
    component.invoiceForm.patchValue({
      invoiceNumber: ' INV-8 ',
      purchaseOrderId: 7,
      supplierId: 5,
      issueDate: '2026-12-01',
      dueDate: '2026-12-30',
    });
    component.lineControls()[0].patchValue({
      description: ' Servicio ',
      quantity: 2,
      unitPrice: 12.5,
    });

    component.saveInvoice();

    expect(invoiceService.create).toHaveBeenCalledWith({
      invoiceNumber: 'INV-8',
      supplierId: 5,
      purchaseOrderId: 7,
      issueDate: '2026-12-01',
      dueDate: '2026-12-30',
      lines: [{ description: 'Servicio', quantity: 2, unitPrice: 12.5 }],
    });
  });
});
