import { computed, inject, Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { catchError, finalize, map, Observable, of, tap } from 'rxjs';

import {
  LoginRequest,
  LogoutRequest,
  RefreshTokenRequest,
  TokenResponse,
  UserRole,
} from '../models/auth.model';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:9000/api/auth';
  private readonly refreshTokenKey = 'procureflow_refresh_token';

  // Access token vive SOLO en memoria (RAM)
  private readonly accessTokenSignal = signal<string | null>(null);

  // Estado reactivo para saber si hay sesión activa
  readonly isAuthenticated = computed(() => this.accessTokenSignal() !== null);
  readonly role = computed(() => this.readRole(this.accessTokenSignal()));

  login(request: LoginRequest): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.apiUrl}/login`, request)
      .pipe(tap((response) => this.saveSession(response)));
  }

  refresh(request: RefreshTokenRequest): Observable<TokenResponse> {
    return this.http
      .post<TokenResponse>(`${this.apiUrl}/refresh`, request)
      .pipe(tap((response) => this.saveSession(response)));
  }

  logout(): Observable<void> {
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) {
      this.clearSession();
      return of(void 0);
    }

    const request: LogoutRequest = { refreshToken };
    return this.http
      .post<void>(`${this.apiUrl}/logout`, request)
      .pipe(finalize(() => this.clearSession()));
  }

  restoreSession(): Observable<boolean> {
    const refreshToken = this.getRefreshToken();
    if (!refreshToken) {
      return of(false);
    }

    return this.refresh({ refreshToken }).pipe(
      map(() => true),
      catchError(() => {
        this.clearSession();
        return of(false);
      }),
    );
  }

  getAccessToken(): string | null {
    return this.accessTokenSignal();
  }

  private saveSession(response: TokenResponse): void {
    this.accessTokenSignal.set(response.accessToken);
    sessionStorage.setItem(this.refreshTokenKey, response.refreshToken);
  }

  private getRefreshToken(): string | null {
    return sessionStorage.getItem(this.refreshTokenKey);
  }

  private clearSession(): void {
    this.accessTokenSignal.set(null);
    sessionStorage.removeItem(this.refreshTokenKey);
  }

  private readRole(token: string | null): UserRole | null {
    const payload = token?.split('.')[1];
    if (!payload) {
      return null;
    }

    try {
      const base64 = payload.replace(/-/g, '+').replace(/_/g, '/');
      const claims: unknown = JSON.parse(
        atob(base64 + '='.repeat((4 - (base64.length % 4)) % 4)),
      );
      if (typeof claims !== 'object' || claims === null || !('role' in claims)) {
        return null;
      }

      const role = claims.role;
      if (
        role === 'REQUESTER' ||
        role === 'APPROVER' ||
        role === 'TREASURY' ||
        role === 'ADMIN'
      ) {
        return role;
      }
    } catch {
      return null;
    }

    return null;
  }
}
