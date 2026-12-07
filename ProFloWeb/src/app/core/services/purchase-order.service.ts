import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { PageResponse } from '../models/page-response.model';
import {
  ApprovalDecisionRequest,
  ApprovalLimitRequest,
  ApprovalLimitResponse,
  ApprovedPurchaseOrderResponse,
  PurchaseOrderRequest,
  PurchaseOrderResponse,
  RejectionRequest,
} from '../models/purchase-order.model';

@Injectable({ providedIn: 'root' })
export class PurchaseOrderService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:9000/api';
  private readonly purchaseOrdersUrl = `${this.apiUrl}/purchase-orders`;
  private readonly approvalLimitsUrl = `${this.apiUrl}/approval-limits`;

  findAll(page = 0, size = 10): Observable<PageResponse<PurchaseOrderResponse>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<PurchaseOrderResponse>>(this.purchaseOrdersUrl, {
      params,
    });
  }

  findById(id: number): Observable<PurchaseOrderResponse> {
    return this.http.get<PurchaseOrderResponse>(`${this.purchaseOrdersUrl}/${id}`);
  }

  findApproved(page = 0, size = 100): Observable<PageResponse<ApprovedPurchaseOrderResponse>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<ApprovedPurchaseOrderResponse>>(
      `${this.purchaseOrdersUrl}/approved`,
      { params },
    );
  }

  create(request: PurchaseOrderRequest): Observable<PurchaseOrderResponse> {
    return this.http.post<PurchaseOrderResponse>(this.purchaseOrdersUrl, request);
  }

  update(id: number, request: PurchaseOrderRequest): Observable<PurchaseOrderResponse> {
    return this.http.put<PurchaseOrderResponse>(`${this.purchaseOrdersUrl}/${id}`, request);
  }

  submit(id: number): Observable<PurchaseOrderResponse> {
    return this.http.post<PurchaseOrderResponse>(`${this.purchaseOrdersUrl}/${id}/submit`, {});
  }

  approve(id: number, request: ApprovalDecisionRequest): Observable<PurchaseOrderResponse> {
    return this.http.post<PurchaseOrderResponse>(
      `${this.purchaseOrdersUrl}/${id}/approve`,
      request,
    );
  }

  reject(id: number, request: RejectionRequest): Observable<PurchaseOrderResponse> {
    return this.http.post<PurchaseOrderResponse>(
      `${this.purchaseOrdersUrl}/${id}/reject`,
      request,
    );
  }

  cancel(id: number): Observable<PurchaseOrderResponse> {
    return this.http.post<PurchaseOrderResponse>(`${this.purchaseOrdersUrl}/${id}/cancel`, {});
  }

  findApprovalLimits(): Observable<ApprovalLimitResponse[]> {
    return this.http.get<ApprovalLimitResponse[]>(this.approvalLimitsUrl);
  }

  saveApprovalLimit(
    role: ApprovalLimitResponse['role'],
    request: ApprovalLimitRequest,
  ): Observable<ApprovalLimitResponse> {
    return this.http.put<ApprovalLimitResponse>(
      `${this.approvalLimitsUrl}/${role}`,
      request,
    );
  }
}
