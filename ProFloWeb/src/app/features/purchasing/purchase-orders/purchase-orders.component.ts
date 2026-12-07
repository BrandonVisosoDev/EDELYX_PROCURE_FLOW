import { CurrencyPipe, DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, computed, inject, OnInit, signal } from '@angular/core';
import {
  FormBuilder,
  FormGroup,
  ReactiveFormsModule,
  Validators,
} from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { EMPTY, Observable, expand, map, reduce } from 'rxjs';

import { ApprovalRole } from '../../../core/models/purchase-order.model';
import {
  ApprovalLimitResponse,
  PurchaseOrderResponse,
  PurchaseOrderStatus,
} from '../../../core/models/purchase-order.model';
import { AuthService } from '../../../core/services/auth.service';
import { PurchaseOrderService } from '../../../core/services/purchase-order.service';
import { SupplierService } from '../../../core/services/supplier.service';
import { SupplierResponse } from '../../../core/models/supplier.model';

@Component({
  selector: 'app-purchase-orders',
  standalone: true,
  imports: [CurrencyPipe, DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './purchase-orders.component.html',
})
export class PurchaseOrdersComponent implements OnInit {
  private readonly authService = inject(AuthService);
  private readonly purchaseOrderService = inject(PurchaseOrderService);
  private readonly supplierService = inject(SupplierService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly role = this.authService.role;
  readonly isRequester = computed(() => this.role() === 'REQUESTER');
  readonly isApprover = computed(
    () => this.role() === 'APPROVER' || this.role() === 'ADMIN',
  );
  readonly isAdmin = computed(() => this.role() === 'ADMIN');

  readonly orders = signal<PurchaseOrderResponse[]>([]);
  readonly suppliers = signal<SupplierResponse[]>([]);
  readonly approvalLimits = signal<ApprovalLimitResponse[]>([]);
  readonly configurableRoles: ApprovalRole[] = ['APPROVER', 'ADMIN'];
  readonly isLoading = signal(true);
  readonly isSaving = signal(false);
  readonly isActing = signal(false);
  readonly errorMessage = signal('');
  readonly actionMessage = signal('');
  readonly actionErrorMessage = signal('');
  readonly supplierErrorMessage = signal('');
  readonly limitsErrorMessage = signal('');
  readonly limitsSuccessMessage = signal('');
  readonly editorErrorMessage = signal('');

  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly isFirst = signal(true);
  readonly isLast = signal(true);
  readonly isEditorOpen = signal(false);
  readonly editingOrder = signal<PurchaseOrderResponse | null>(null);
  readonly selectedOrder = signal<PurchaseOrderResponse | null>(null);
  readonly decisionComment = signal('');
  readonly rejectionReason = signal('');

  readonly orderForm = this.formBuilder.nonNullable.group({
    supplierId: [0, [Validators.required, Validators.min(1)]],
    description: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(500)]],
    lines: this.formBuilder.array([this.createLineForm()], Validators.minLength(1)),
  });

  readonly limitForm = this.formBuilder.nonNullable.group({
    role: this.formBuilder.nonNullable.control<ApprovalRole>('APPROVER'),
    maxAmount: [
      0,
      [
        Validators.required,
        Validators.min(0),
        Validators.pattern(/^\d+(\.\d{1,2})?$/),
      ],
    ],
  });

  ngOnInit(): void {
    this.loadOrders();
    this.loadSuppliers();
    if (this.isAdmin()) {
      this.loadApprovalLimits();
    }
  }

  lineControls() {
    return this.orderForm.controls.lines.controls;
  }

  lineTotal(index: number): number {
    const line = this.lineControls()[index].getRawValue();
    return Number(line.quantity) * Number(line.unitPrice);
  }

  estimatedTotal(): number {
    return this.lineControls().reduce(
      (total, _line, index) => total + this.lineTotal(index),
      0,
    );
  }

  addLine(): void {
    this.orderForm.controls.lines.push(this.createLineForm());
  }

  removeLine(index: number): void {
    if (this.lineControls().length > 1) {
      this.orderForm.controls.lines.removeAt(index);
    }
  }

  loadOrders(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');
    this.purchaseOrderService.findAll(this.currentPage(), 10).subscribe({
      next: (page) => {
        this.orders.set(page.content);
        this.currentPage.set(page.number);
        this.totalPages.set(page.totalPages);
        this.isFirst.set(page.first);
        this.isLast.set(page.last);
        this.isLoading.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.errorMessage.set(
          this.describeError(error, 'No se pudieron cargar las órdenes de compra.'),
        );
        this.isLoading.set(false);
      },
    });
  }

  loadSuppliers(): void {
    this.supplierErrorMessage.set('');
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
      next: (page) => {
        this.suppliers.set(page);
      },
      error: (error: HttpErrorResponse) => {
        this.supplierErrorMessage.set(
          this.describeError(error, 'No se pudieron cargar los proveedores activos.'),
        );
      },
      });
  }

  loadApprovalLimits(): void {
    this.limitsErrorMessage.set('');
    this.purchaseOrderService.findApprovalLimits().subscribe({
      next: (limits) => this.approvalLimits.set(limits),
      error: (error: HttpErrorResponse) => {
        this.limitsErrorMessage.set(
          this.describeError(error, 'No se pudieron cargar los límites de aprobación.'),
        );
      },
    });
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || page === this.currentPage()) {
      return;
    }
    this.currentPage.set(page);
    this.loadOrders();
  }

  openCreateForm(): void {
    this.editingOrder.set(null);
    this.editorErrorMessage.set('');
    this.orderForm.reset({ supplierId: 0, description: '' });
    this.orderForm.controls.lines.clear();
    this.orderForm.controls.lines.push(this.createLineForm());
    this.isEditorOpen.set(true);
  }

  openEditForm(order: PurchaseOrderResponse): void {
    this.editingOrder.set(order);
    this.editorErrorMessage.set('');
    this.orderForm.reset({
      supplierId: order.supplierId,
      description: order.description,
    });
    this.orderForm.controls.lines.clear();
    order.lines.forEach((line) => {
      this.orderForm.controls.lines.push(
        this.formBuilder.nonNullable.group({
          description: [
            line.description,
            [Validators.required, Validators.pattern(/\S/), Validators.maxLength(255)],
          ],
          quantity: [line.quantity, [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
          unitPrice: [
            line.unitPrice,
            [
              Validators.required,
              Validators.min(0.01),
              Validators.pattern(/^\d+(\.\d{1,2})?$/),
            ],
          ],
        }),
      );
    });
    this.isEditorOpen.set(true);
  }

  closeEditor(): void {
    this.isEditorOpen.set(false);
    this.editingOrder.set(null);
    this.editorErrorMessage.set('');
  }

  saveOrder(): void {
    this.orderForm.markAllAsTouched();
    if (this.orderForm.invalid || this.isSaving()) {
      return;
    }

    const value = this.orderForm.getRawValue();
    const request = {
      supplierId: value.supplierId,
      description: value.description.trim(),
      lines: value.lines.map((line) => ({
        description: line.description.trim(),
        quantity: line.quantity,
        unitPrice: line.unitPrice,
      })),
    };
    const order = this.editingOrder();
    const operation = order
      ? this.purchaseOrderService.update(order.id, request)
      : this.purchaseOrderService.create(request);

    this.isSaving.set(true);
    this.editorErrorMessage.set('');
    operation.subscribe({
      next: () => {
        this.closeEditor();
        this.actionMessage.set(order ? 'Borrador actualizado.' : 'Borrador creado.');
        this.loadOrders();
        this.isSaving.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.editorErrorMessage.set(
          this.describeError(error, 'No se pudo guardar el borrador.'),
        );
        this.isSaving.set(false);
      },
    });
  }

  openDetails(order: PurchaseOrderResponse): void {
    this.selectedOrder.set(order);
    this.decisionComment.set('');
    this.rejectionReason.set('');
    this.actionErrorMessage.set('');
  }

  closeDetails(): void {
    this.selectedOrder.set(null);
    this.actionErrorMessage.set('');
    this.decisionComment.set('');
    this.rejectionReason.set('');
  }

  submitOrder(order: PurchaseOrderResponse): void {
    if (!window.confirm(`¿Enviar la orden ${order.number} a aprobación?`)) {
      return;
    }
    this.runOrderAction(
      this.purchaseOrderService.submit(order.id),
      'La orden se envió a aprobación.',
    );
  }

  cancelOrder(order: PurchaseOrderResponse): void {
    if (!window.confirm(`¿Cancelar la orden ${order.number}?`)) {
      return;
    }
    this.runOrderAction(
      this.purchaseOrderService.cancel(order.id),
      'La orden fue cancelada.',
    );
  }

  approveSelectedOrder(): void {
    const order = this.selectedOrder();
    if (!order) {
      return;
    }
    this.runOrderAction(
      this.purchaseOrderService.approve(order.id, {
        comment: this.decisionComment().trim() || undefined,
      }),
      'La orden fue aprobada.',
    );
  }

  rejectSelectedOrder(): void {
    const order = this.selectedOrder();
    const reason = this.rejectionReason().trim();
    if (!order) {
      return;
    }
    if (!reason) {
      this.actionErrorMessage.set('Escribe el motivo del rechazo para continuar.');
      return;
    }
    this.runOrderAction(
      this.purchaseOrderService.reject(order.id, { reason }),
      'La orden fue rechazada.',
    );
  }

  saveLimit(): void {
    this.limitForm.markAllAsTouched();
    if (this.limitForm.invalid) {
      return;
    }

    const { role, maxAmount } = this.limitForm.getRawValue();
    this.limitsErrorMessage.set('');
    this.limitsSuccessMessage.set('');
    this.purchaseOrderService.saveApprovalLimit(role, { maxAmount }).subscribe({
      next: () => {
        this.limitsSuccessMessage.set(`Límite de ${this.roleLabel(role)} actualizado.`);
        this.loadApprovalLimits();
      },
      error: (error: HttpErrorResponse) => {
        this.limitsErrorMessage.set(
          this.describeError(error, 'No se pudo guardar el límite de aprobación.'),
        );
      },
    });
  }

  selectLimit(limitRole: ApprovalRole): void {
    const limit = this.approvalLimits().find((item) => item.role === limitRole);
    this.limitForm.patchValue({
      role: limitRole,
      maxAmount: limit?.maxAmount ?? 0,
    });
    this.limitsSuccessMessage.set('');
  }

  approvalLimitForRole(role: ApprovalRole): ApprovalLimitResponse | undefined {
    return this.approvalLimits().find((limit) => limit.role === role);
  }

  onDecisionCommentInput(event: Event): void {
    if (event.target instanceof HTMLTextAreaElement) {
      this.decisionComment.set(event.target.value);
    }
  }

  onRejectionReasonInput(event: Event): void {
    if (event.target instanceof HTMLTextAreaElement) {
      this.rejectionReason.set(event.target.value);
    }
  }

  supplierName(supplierId: number): string {
    return (
      this.suppliers().find((supplier) => supplier.id === supplierId)?.name ??
      `Proveedor #${supplierId}`
    );
  }

  statusLabel(status: PurchaseOrderStatus): string {
    const labels: Record<PurchaseOrderStatus, string> = {
      DRAFT: 'Borrador',
      PENDING_APPROVAL: 'Pendiente',
      APPROVED: 'Aprobada',
      REJECTED: 'Rechazada',
      CANCELLED: 'Cancelada',
    };
    return labels[status];
  }

  roleLabel(role: ApprovalRole): string {
    return role === 'ADMIN' ? 'Administración' : 'Aprobador';
  }

  canEdit(order: PurchaseOrderResponse): boolean {
    return this.isRequester() && order.status === 'DRAFT';
  }

  canCancel(order: PurchaseOrderResponse): boolean {
    return (
      this.isRequester() &&
      (order.status === 'DRAFT' || order.status === 'PENDING_APPROVAL')
    );
  }

  onLogout(): void {
    this.authService.logout().subscribe({
      next: () => {
        void this.router.navigate(['/login']);
      },
      error: () => {
        void this.router.navigate(['/login']);
      },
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
        [
          Validators.required,
          Validators.min(0.01),
          Validators.pattern(/^\d+(\.\d{1,2})?$/),
        ],
      ],
    });
  }

  private runOrderAction(
    operation: Observable<PurchaseOrderResponse>,
    successMessage: string,
  ): void {
    if (this.isActing()) {
      return;
    }
    this.isActing.set(true);
    this.actionErrorMessage.set('');
    operation.subscribe({
      next: (updatedOrder) => {
        if (this.selectedOrder()?.id === updatedOrder.id) {
          this.selectedOrder.set(updatedOrder);
        }
        this.actionMessage.set(successMessage);
        this.loadOrders();
        this.isActing.set(false);
      },
      error: (error: HttpErrorResponse) => {
        this.actionErrorMessage.set(
          this.describeError(error, 'No se pudo completar la operación.'),
        );
        this.isActing.set(false);
      },
    });
  }

  private describeError(error: HttpErrorResponse, fallback: string): string {
    const responseBody = error.error as { detail?: unknown } | null;
    if (typeof responseBody?.detail === 'string' && responseBody.detail.trim()) {
      return responseBody.detail;
    }
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor. Verifica que esté disponible.';
    }
    if (error.status === 401) {
      return 'La sesión expiró. Inicia sesión nuevamente.';
    }
    if (error.status === 403) {
      return 'Tu rol no tiene permiso para realizar esta acción.';
    }
    if (error.status === 400) {
      return 'Revisa los datos ingresados e inténtalo nuevamente.';
    }
    if (error.status === 404) {
      return 'El recurso solicitado ya no está disponible.';
    }
    if (error.status === 409) {
      return 'La orden cambió de estado y ya no permite esta acción.';
    }
    return fallback;
  }
}
