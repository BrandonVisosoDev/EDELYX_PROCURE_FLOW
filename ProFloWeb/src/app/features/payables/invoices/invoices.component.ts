import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EMPTY, expand, map, Observable, of, reduce } from 'rxjs';

import {
  InvoiceStatus,
  PaymentMethod,
  SupplierInvoiceRequest,
  SupplierInvoiceResponse,
} from '../../../core/models/invoice.model';
import { ApprovedPurchaseOrderResponse } from '../../../core/models/purchase-order.model';
import { PageResponse } from '../../../core/models/page-response.model';
import { SupplierResponse } from '../../../core/models/supplier.model';
import { AuthService } from '../../../core/services/auth.service';
import { InvoiceService } from '../../../core/services/invoice.service';
import { PurchaseOrderService } from '../../../core/services/purchase-order.service';
import { SupplierService } from '../../../core/services/supplier.service';

@Component({
  selector: 'app-invoices',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './invoices.component.html',
})
export class InvoicesComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly invoiceService = inject(InvoiceService);
  private readonly purchaseOrderService = inject(PurchaseOrderService);
  private readonly supplierService = inject(SupplierService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly role = this.authService.role;
  readonly invoices = signal<SupplierInvoiceResponse[]>([]);
  readonly suppliers = signal<SupplierResponse[]>([]);
  readonly approvedOrders = signal<ApprovedPurchaseOrderResponse[]>([]);
  readonly isLoading = signal(true);
  readonly isSaving = signal(false);
  readonly isActing = signal(false);
  readonly errorMessage = signal('');
  readonly referenceErrorMessage = signal('');
  readonly editorErrorMessage = signal('');
  readonly actionErrorMessage = signal('');
  readonly actionMessage = signal('');
  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly isFirst = signal(true);
  readonly isLast = signal(true);
  readonly isEditorOpen = signal(false);
  readonly editingInvoice = signal<SupplierInvoiceResponse | null>(null);
  readonly selectedInvoice = signal<SupplierInvoiceResponse | null>(null);

  readonly invoiceForm = this.formBuilder.nonNullable.group({
    invoiceNumber: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    purchaseOrderId: [0, [Validators.required, Validators.min(1)]],
    supplierId: [0, [Validators.required, Validators.min(1)]],
    issueDate: ['', Validators.required],
    dueDate: ['', Validators.required],
    lines: this.formBuilder.array([this.createLineForm()], Validators.minLength(1)),
  });

  readonly paymentForm = this.formBuilder.nonNullable.group({
    amount: [
      0,
      [
        Validators.required,
        Validators.min(0.01),
        Validators.pattern(/^\d+(\.\d{1,2})?$/),
      ],
    ],
    paymentDate: [new Date().toISOString().slice(0, 10), Validators.required],
    method: this.formBuilder.nonNullable.control<PaymentMethod>('TRANSFER'),
    reference: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
  });

  ngOnInit(): void {
    this.loadInvoices();
    this.loadReferenceData();
  }

  lineControls() {
    return this.invoiceForm.controls.lines.controls;
  }

  estimatedTotal(): number {
    return this.lineControls().reduce((total, line) => {
      const value = line.getRawValue();
      return total + Number(value.quantity) * Number(value.unitPrice);
    }, 0);
  }

  addLine(): void {
    this.invoiceForm.controls.lines.push(this.createLineForm());
  }

  removeLine(index: number): void {
    if (this.lineControls().length > 1) {
      this.invoiceForm.controls.lines.removeAt(index);
    }
  }

  loadInvoices(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');
    this.invoiceService.findAll(this.currentPage(), 10).subscribe({
      next: (page) => this.applyInvoicePage(page),
      error: (error: HttpErrorResponse) => {
        this.errorMessage.set(this.describeError(error, 'No se pudieron cargar las facturas.'));
        this.isLoading.set(false);
      },
    });
  }

  loadReferenceData(): void {
    this.referenceErrorMessage.set('');
    this.supplierService
      .findAll(0, 100)
      .pipe(
        expand((page) =>
          page.last ? EMPTY : this.supplierService.findAll(page.number + 1, 100),
        ),
        reduce(
          (suppliers, page) => suppliers.concat(page.content),
          [] as SupplierResponse[],
        ),
        map((suppliers) => suppliers.filter((supplier) => supplier.status === 'ACTIVE')),
      )
      .subscribe({
        next: (suppliers) => this.suppliers.set(suppliers),
        error: (error: HttpErrorResponse) => {
          this.referenceErrorMessage.set(
            this.describeError(error, 'No se pudieron cargar los proveedores activos.'),
          );
        },
      });

    this.loadApprovedOrders();
  }

  loadApprovedOrders(): void {
    this.purchaseOrderService.findApproved(0, 100).subscribe({
      next: (page) => this.collectApprovedOrders(page),
      error: (error: HttpErrorResponse) => {
        this.referenceErrorMessage.set(
          this.describeError(error, 'No se pudieron cargar las órdenes aprobadas.'),
        );
      },
    });
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || page === this.currentPage()) {
      return;
    }
    this.currentPage.set(page);
    this.loadInvoices();
  }

  openCreateForm(): void {
    this.editingInvoice.set(null);
    this.editorErrorMessage.set('');
    this.invoiceForm.reset({
      invoiceNumber: '',
      purchaseOrderId: 0,
      supplierId: 0,
      issueDate: new Date().toISOString().slice(0, 10),
      dueDate: '',
    });
    this.invoiceForm.controls.lines.clear();
    this.invoiceForm.controls.lines.push(this.createLineForm());
    this.isEditorOpen.set(true);
  }

  openEditForm(invoice: SupplierInvoiceResponse): void {
    this.editingInvoice.set(invoice);
    this.editorErrorMessage.set('');
    this.invoiceForm.reset({
      invoiceNumber: invoice.invoiceNumber,
      purchaseOrderId: invoice.purchaseOrderId,
      supplierId: invoice.supplierId,
      issueDate: invoice.issueDate,
      dueDate: invoice.dueDate,
    });
    this.invoiceForm.controls.lines.clear();
    invoice.lines.forEach((line) => {
      this.invoiceForm.controls.lines.push(
        this.formBuilder.nonNullable.group({
          description: [
            line.description,
            [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)],
          ],
          quantity: [line.quantity, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
          unitPrice: [
            line.unitPrice,
            [Validators.required, Validators.min(0.01), Validators.pattern(/^\d+(\.\d{1,2})?$/)],
          ],
        }),
      );
    });
    this.isEditorOpen.set(true);
  }

  closeEditor(): void {
    this.isEditorOpen.set(false);
    this.editingInvoice.set(null);
    this.editorErrorMessage.set('');
  }

  onPurchaseOrderChange(): void {
    const selectedOrder = this.approvedOrders().find(
      (order) => order.id === Number(this.invoiceForm.controls.purchaseOrderId.value),
    );
    if (selectedOrder) {
      this.invoiceForm.controls.supplierId.setValue(selectedOrder.supplierId);
    }
  }

  saveInvoice(): void {
    this.invoiceForm.markAllAsTouched();
    if (this.invoiceForm.invalid || this.isSaving()) {
      return;
    }
    const value = this.invoiceForm.getRawValue();
    if (value.dueDate < value.issueDate) {
      this.editorErrorMessage.set('La fecha de vencimiento no puede ser anterior a la emisión.');
      return;
    }
    const request: SupplierInvoiceRequest = {
      invoiceNumber: value.invoiceNumber.trim(),
      purchaseOrderId: value.purchaseOrderId,
      supplierId: value.supplierId,
      issueDate: value.issueDate,
      dueDate: value.dueDate,
      lines: value.lines.map((line) => ({
        description: line.description.trim(),
        quantity: line.quantity,
        unitPrice: line.unitPrice,
      })),
    };
    const invoice = this.editingInvoice();
    const operation = invoice
      ? this.invoiceService.update(invoice.id, request)
      : this.invoiceService.create(request);
    this.isSaving.set(true);
    this.editorErrorMessage.set('');
    operation.subscribe({
      next: () => {
        this.closeEditor();
        this.actionMessage.set(invoice ? 'Factura actualizada.' : 'Factura registrada.');
        this.loadInvoices();
        this.loadApprovedOrders();
        this.isSaving.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.editorErrorMessage.set(this.describeError(error, 'No se pudo guardar la factura.'));
        this.isSaving.set(false);
      },
    });
  }

  openDetails(invoice: SupplierInvoiceResponse): void {
    this.selectedInvoice.set(invoice);
    this.actionErrorMessage.set('');
    this.paymentForm.reset({
      amount: invoice.outstandingAmount,
      paymentDate: new Date().toISOString().slice(0, 10),
      method: 'TRANSFER',
      reference: '',
    });
  }

  closeDetails(): void {
    this.selectedInvoice.set(null);
    this.actionErrorMessage.set('');
  }

  matchInvoice(invoice: SupplierInvoiceResponse): void {
    this.runInvoiceAction(
      this.invoiceService.match(invoice.id),
      'Conciliación completada.',
    );
  }

  approveInvoice(invoice: SupplierInvoiceResponse): void {
    this.runInvoiceAction(
      this.invoiceService.approveForPayment(invoice.id),
      'Factura autorizada para pago.',
    );
  }

  registerPayment(): void {
    const invoice = this.selectedInvoice();
    this.paymentForm.markAllAsTouched();
    if (!invoice || this.paymentForm.invalid || this.isActing()) {
      return;
    }
    const request = this.paymentForm.getRawValue();
    if (request.amount > invoice.outstandingAmount) {
      this.actionErrorMessage.set('El pago no puede exceder el saldo pendiente.');
      return;
    }
    this.runPaymentAction(
      this.invoiceService.registerPayment(invoice.id, request),
      'Pago registrado.',
      invoice.id,
    );
  }

  cancelPayment(paymentId: number, invoiceId: number): void {
    if (!window.confirm('¿Cancelar este registro de pago?')) {
      return;
    }
    this.runPaymentAction(
      this.invoiceService.cancelPayment(paymentId),
      'Pago cancelado; el saldo de la factura fue actualizado.',
      invoiceId,
    );
  }

  supplierName(id: number): string {
    return this.suppliers().find((supplier) => supplier.id === id)?.name ?? `Proveedor #${id}`;
  }

  selectedSupplierName(): string {
    const supplierId = this.invoiceForm.controls.supplierId.value;
    return supplierId > 0 ? this.supplierName(supplierId) : 'Se asigna desde la orden';
  }

  invoiceStatusLabel(status: InvoiceStatus): string {
    const labels: Record<InvoiceStatus, string> = {
      REGISTERED: 'Registrada',
      MATCHED: 'Conciliada',
      MISMATCHED: 'Con diferencia',
      APPROVED_FOR_PAYMENT: 'Autorizada para pago',
      PAID: 'Pagada',
    };
    return labels[status];
  }

  paymentMethodLabel(method: PaymentMethod): string {
    const labels: Record<PaymentMethod, string> = {
      TRANSFER: 'Transferencia',
      CHECK: 'Cheque',
      CASH: 'Efectivo',
    };
    return labels[method];
  }

  isEditable(invoice: SupplierInvoiceResponse): boolean {
    return invoice.status === 'REGISTERED' || invoice.status === 'MISMATCHED';
  }

  onLogout(): void {
    this.authService.logout().subscribe({
      next: () => void this.router.navigate(['/login']),
      error: () => void this.router.navigate(['/login']),
    });
  }

  private createLineForm() {
    return this.formBuilder.nonNullable.group({
      description: [
        '',
        [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)],
      ],
      quantity: [1, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
      unitPrice: [
        0.01,
        [Validators.required, Validators.min(0.01), Validators.pattern(/^\d+(\.\d{1,2})?$/)],
      ],
    });
  }

  private applyInvoicePage(page: PageResponse<SupplierInvoiceResponse>): void {
    this.invoices.set(page.content);
    this.currentPage.set(page.number);
    this.totalPages.set(page.totalPages);
    this.isFirst.set(page.first);
    this.isLast.set(page.last);
    this.isLoading.set(false);
  }

  private collectApprovedOrders(firstPage: PageResponse<ApprovedPurchaseOrderResponse>): void {
    of(firstPage)
      .pipe(
        expand((page) =>
          page.last ? EMPTY : this.purchaseOrderService.findApproved(page.number + 1, 100),
        ),
        reduce(
          (orders, page) => orders.concat(page.content),
          [] as ApprovedPurchaseOrderResponse[],
        ),
      )
      .subscribe({
        next: (orders) => this.approvedOrders.set(orders),
        error: (error: HttpErrorResponse) => {
          this.referenceErrorMessage.set(
            this.describeError(error, 'No se pudieron cargar las órdenes aprobadas.'),
          );
        },
      });
    if (firstPage.content.length === 0 && !firstPage.last) {
      this.approvedOrders.set([]);
    }
  }

  private runInvoiceAction(
    operation: Observable<SupplierInvoiceResponse>,
    successMessage: string,
  ): void {
    if (this.isActing()) {
      return;
    }
    this.isActing.set(true);
    this.actionErrorMessage.set('');
    operation.subscribe({
      next: (invoice) => {
        this.actionMessage.set(successMessage);
        this.loadInvoices();
        if (this.selectedInvoice()?.id === invoice.id) {
          this.selectedInvoice.set(invoice);
        }
        this.isActing.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.actionErrorMessage.set(this.describeError(error, 'No se pudo completar la acción.'));
        this.isActing.set(false);
      },
    });
  }

  private runPaymentAction(
    operation: Observable<unknown>,
    successMessage: string,
    invoiceId: number,
  ): void {
    if (this.isActing()) {
      return;
    }
    this.isActing.set(true);
    this.actionErrorMessage.set('');
    operation.subscribe({
      next: () => {
        this.actionMessage.set(successMessage);
        this.loadInvoices();
        this.invoiceService.findAll(this.currentPage(), 10).subscribe({
          next: (page) => {
            const invoice = page.content.find((item) => item.id === invoiceId);
            if (invoice) {
              this.selectedInvoice.set(invoice);
            }
          },
          error: (error: HttpErrorResponse) => {
            this.actionErrorMessage.set(
              this.describeError(error, 'El pago se guardó, pero no se pudo actualizar el detalle.'),
            );
          },
        });
        this.isActing.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.actionErrorMessage.set(this.describeError(error, 'No se pudo registrar el pago.'));
        this.isActing.set(false);
      },
    });
  }

  private describeError(error: HttpErrorResponse, fallback: string): string {
    const body = error.error as { detail?: unknown } | null;
    if (typeof body?.detail === 'string' && body.detail.trim()) {
      return body.detail;
    }
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que esté disponible.';
    }
    if (error.status === 401) {
      return 'La sesión expiró. Inicia sesión nuevamente.';
    }
    if (error.status === 403) {
      return 'Tu rol no tiene permiso para esta operación.';
    }
    if (error.status === 400) {
      return 'Revisa los datos ingresados.';
    }
    if (error.status === 404) {
      return 'La factura u orden solicitada ya no existe.';
    }
    if (error.status === 409) {
      return 'La factura cambió de estado y ya no permite esta acción.';
    }
    return fallback;
  }
}
