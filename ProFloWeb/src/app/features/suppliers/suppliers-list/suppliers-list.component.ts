import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';

import { AuthService } from '../../../core/services/auth.service';
import { SupplierService } from '../../../core/services/supplier.service';
import { SupplierRequest, SupplierResponse } from '../../../core/models/supplier.model';
import { SupplierFormComponent } from '../supplier-form/supplier-form.component';

@Component({
  selector: 'app-suppliers-list',
  standalone: true,
  imports: [RouterLink, SupplierFormComponent],
  templateUrl: './suppliers-list.component.html',
})
export class SuppliersListComponent implements OnInit {
  private readonly supplierService = inject(SupplierService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly role = this.authService.role;
  readonly suppliers = signal<SupplierResponse[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal('');
  readonly formErrorMessage = signal('');
  readonly actionErrorMessage = signal('');

  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly isFirst = signal(true);
  readonly isLast = signal(true);

  readonly isFormOpen = signal(false);
  readonly selectedSupplier = signal<SupplierResponse | null>(null);

  ngOnInit(): void {
    this.loadSuppliers();
  }

  loadSuppliers(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');
    this.actionErrorMessage.set('');

    this.supplierService.findAll(this.currentPage(), 10).subscribe({
      next: (page) => {
        this.suppliers.set(page.content);
        this.currentPage.set(page.number);
        this.totalPages.set(page.totalPages);
        this.isFirst.set(page.first);
        this.isLast.set(page.last);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudieron cargar los proveedores.');
        this.isLoading.set(false);
      },
    });
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || page === this.currentPage()) {
      return;
    }

    this.currentPage.set(page);
    this.loadSuppliers();
  }

  openCreateForm(): void {
    this.selectedSupplier.set(null);
    this.formErrorMessage.set('');
    this.actionErrorMessage.set('');
    this.isFormOpen.set(true);
  }

  openEditForm(supplier: SupplierResponse): void {
    this.selectedSupplier.set(supplier);
    this.formErrorMessage.set('');
    this.actionErrorMessage.set('');
    this.isFormOpen.set(true);
  }

  closeForm(): void {
    this.isFormOpen.set(false);
    this.selectedSupplier.set(null);
    this.formErrorMessage.set('');
  }

  saveSupplier(request: SupplierRequest): void {
    const supplier = this.selectedSupplier();
    this.formErrorMessage.set('');

    const operation = supplier
      ? this.supplierService.update(supplier.id, request)
      : this.supplierService.create(request);

    operation.subscribe({
      next: () => {
        this.closeForm();
        this.loadSuppliers();
      },
      error: (error: HttpErrorResponse) => {
        if (error.status === 403) {
          this.formErrorMessage.set('Esta acción requiere el rol ADMIN.');
        } else if (error.status === 400 || error.status === 409) {
          const detail = error.error?.detail;

          if (typeof detail === 'string') {
            this.formErrorMessage.set(detail);
          } else {
            this.formErrorMessage.set('Revisa los datos del proveedor.');
          }
        } else {
          this.formErrorMessage.set('No se pudo guardar el proveedor.');
        }
      },
    });
  }

  onDeactivate(supplier: SupplierResponse): void {
    if (!window.confirm(`¿Desactivar al proveedor "${supplier.name}"?`)) {
      return;
    }

    this.actionErrorMessage.set('');
    this.supplierService.deactivate(supplier.id).subscribe({
      next: () => this.loadSuppliers(),
      error: (error: HttpErrorResponse) => {
        if (error.status === 403) {
          this.actionErrorMessage.set('Esta acción requiere el rol ADMIN.');
        } else if (error.status === 404) {
          this.actionErrorMessage.set('El proveedor ya no existe.');
        } else {
          this.actionErrorMessage.set('No se pudo desactivar el proveedor.');
        }
      },
    });
  }

  onLogout(): void {
    this.authService.logout().subscribe({
      next: () => {
        void this.router.navigate(['/login']);
      },
    });
  }
}
