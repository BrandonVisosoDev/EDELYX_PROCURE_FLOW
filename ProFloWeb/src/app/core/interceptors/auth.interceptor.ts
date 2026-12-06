import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { AuthService } from '../services/auth.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authService = inject(AuthService);
  const accessToken = authService.getAccessToken();

  const isBackendApi = req.url.startsWith('http://localhost:9000/api/');
  const isPublicAuthEndpoint =
    req.url.endsWith('/api/auth/login') || req.url.endsWith('/api/auth/refresh');

  if (!accessToken || !isBackendApi || isPublicAuthEndpoint) {
    return next(req);
  }

  const authorizedRequest = req.clone({
    setHeaders: {
      Authorization: `Bearer ${accessToken}`,
    },
  });

  return next(authorizedRequest);
};
