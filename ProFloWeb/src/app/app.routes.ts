import { Routes } from '@angular/router';
import { authGuard } from './core/guards/auth.guard';
import { roleGuard } from './core/guards/role.guard';

export const routes: Routes = [
  {
    path: '',
    pathMatch: 'full',
    redirectTo: 'login',
  },
  {
    path: 'login',
    loadComponent: () =>
      import('./features/auth/login/login.component').then((component) => component.LoginComponent),
  },
  {
    path: 'suppliers',
    canActivate: [authGuard],
    loadComponent: () =>
      import('./features/suppliers/suppliers-list/suppliers-list.component').then(
        (component) => component.SuppliersListComponent,
      ),
  },
  {
    path: 'purchase-orders',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['REQUESTER', 'APPROVER', 'ADMIN'] },
    loadComponent: () =>
      import('./features/purchasing/purchase-orders/purchase-orders.component').then(
        (component) => component.PurchaseOrdersComponent,
      ),
  },
  {
    path: 'invoices',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['TREASURY', 'ADMIN'] },
    loadComponent: () =>
      import('./features/payables/invoices/invoices.component').then(
        (component) => component.InvoicesComponent,
      ),
  },
  {
    path: 'audit-events',
    canActivate: [authGuard, roleGuard],
    data: { roles: ['ADMIN'] },
    loadComponent: () =>
      import('./features/audit/audit-events/audit-events.component').then(
        (component) => component.AuditEventsComponent,
      ),
  },
];
