import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from '../services/auth.service';

export const roleGuard: CanActivateFn = (route) => {
  const authService = inject(AuthService);
  const router = inject(Router);
  const allowedRoles: unknown = route.data['roles'];
  const role = authService.role();

  if (
    role &&
    Array.isArray(allowedRoles) &&
    allowedRoles.every((allowedRole: unknown) => typeof allowedRole === 'string') &&
    allowedRoles.includes(role)
  ) {
    return true;
  }

  return router.createUrlTree(['/suppliers']);
};
