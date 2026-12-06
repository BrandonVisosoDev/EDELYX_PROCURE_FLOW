import { Component, inject, OnInit, signal } from '@angular/core';
import { Router } from '@angular/router';

import { SupplierResponse } from '../../../core/models/supplier.model';
import { AuthService } from '../../../core/services/auth.service';
import { SupplierService } from '../../../core/services/supplier.service';

@Component({
  selector: 'app-suppliers-list',
  standalone: true,
  templateUrl: './suppliers-list.component.html',
})
export class SuppliersListComponent implements OnInit {
  private readonly supplierService = inject(SupplierService);
  private readonly authService = inject(AuthService);
  private readonly router = inject(Router);

  readonly suppliers = signal<SupplierResponse[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal('');

  ngOnInit(): void {
    this.loadSuppliers();
  }

  loadSuppliers(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');

    this.supplierService.findAll(0, 10).subscribe({
      next: (page) => {
        this.suppliers.set(page.content);
        this.isLoading.set(false);
      },
      error: () => {
        this.errorMessage.set('No se pudieron cargar los proveedores.');
        this.isLoading.set(false);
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
