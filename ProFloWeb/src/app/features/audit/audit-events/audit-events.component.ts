import { DatePipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';

import { AuditEventResponse } from '../../../core/models/audit-event.model';
import { AuthService } from '../../../core/services/auth.service';
import { AuditService } from '../../../core/services/audit.service';

@Component({
  selector: 'app-audit-events',
  standalone: true,
  imports: [DatePipe, ReactiveFormsModule, RouterLink],
  templateUrl: './audit-events.component.html',
})
export class AuditEventsComponent implements OnInit {
  private readonly auditService = inject(AuditService);
  private readonly authService = inject(AuthService);
  private readonly formBuilder = inject(FormBuilder);
  private readonly router = inject(Router);

  readonly events = signal<AuditEventResponse[]>([]);
  readonly isLoading = signal(true);
  readonly errorMessage = signal('');
  readonly currentPage = signal(0);
  readonly totalPages = signal(0);
  readonly isFirst = signal(true);
  readonly isLast = signal(true);

  readonly filterForm = this.formBuilder.nonNullable.group({
    entityType: [''],
    entityId: ['', [Validators.pattern(/^\d+$/)]],
  });

  ngOnInit(): void {
    this.loadEvents();
  }

  loadEvents(): void {
    this.isLoading.set(true);
    this.errorMessage.set('');
    const filter = this.filterForm.getRawValue();
    const entityId = filter.entityId.trim() ? Number(filter.entityId) : null;
    this.auditService
      .findAll(this.currentPage(), 50, filter.entityType.trim(), entityId)
      .subscribe({
        next: (page) => {
          this.events.set(page.content);
          this.currentPage.set(page.number);
          this.totalPages.set(page.totalPages);
          this.isFirst.set(page.first);
          this.isLast.set(page.last);
          this.isLoading.set(false);
        },
        error: (error: HttpErrorResponse) => {
          this.errorMessage.set(this.describeError(error));
          this.isLoading.set(false);
        },
      });
  }

  applyFilters(): void {
    this.filterForm.markAllAsTouched();
    if (this.filterForm.invalid) {
      return;
    }
    this.currentPage.set(0);
    this.loadEvents();
  }

  goToPage(page: number): void {
    if (page < 0 || page >= this.totalPages() || page === this.currentPage()) {
      return;
    }
    this.currentPage.set(page);
    this.loadEvents();
  }

  onLogout(): void {
    this.authService.logout().subscribe({
      next: () => void this.router.navigate(['/login']),
      error: () => void this.router.navigate(['/login']),
    });
  }

  private describeError(error: HttpErrorResponse): string {
    const body = error.error as { detail?: unknown } | null;
    if (typeof body?.detail === 'string' && body.detail.trim()) {
      return body.detail;
    }
    if (error.status === 401) {
      return 'La sesión expiró. Inicia sesión nuevamente.';
    }
    if (error.status === 403) {
      return 'Solo ADMIN puede consultar la auditoría.';
    }
    if (error.status === 0) {
      return 'No se pudo conectar con el servidor.';
    }
    return 'No se pudo cargar el historial de auditoría.';
  }
}
