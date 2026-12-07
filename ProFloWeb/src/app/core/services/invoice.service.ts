import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { PageResponse } from '../models/page-response.model';
import {
  PaymentRequest,
  PaymentResponse,
  SupplierInvoiceRequest,
  SupplierInvoiceResponse,
} from '../models/invoice.model';

@Injectable({ providedIn: 'root' })
export class InvoiceService {
  private readonly http = inject(HttpClient);
  private readonly invoicesUrl = 'http://localhost:9000/api/invoices';
  private readonly paymentsUrl = 'http://localhost:9000/api/payments';

  findAll(page = 0, size = 10): Observable<PageResponse<SupplierInvoiceResponse>> {
    const params = new HttpParams().set('page', page).set('size', size);
    return this.http.get<PageResponse<SupplierInvoiceResponse>>(this.invoicesUrl, { params });
  }

  create(request: SupplierInvoiceRequest): Observable<SupplierInvoiceResponse> {
    return this.http.post<SupplierInvoiceResponse>(this.invoicesUrl, request);
  }

  update(id: number, request: SupplierInvoiceRequest): Observable<SupplierInvoiceResponse> {
    return this.http.put<SupplierInvoiceResponse>(`${this.invoicesUrl}/${id}`, request);
  }

  match(id: number): Observable<SupplierInvoiceResponse> {
    return this.http.post<SupplierInvoiceResponse>(`${this.invoicesUrl}/${id}/match`, {});
  }

  approveForPayment(id: number): Observable<SupplierInvoiceResponse> {
    return this.http.post<SupplierInvoiceResponse>(
      `${this.invoicesUrl}/${id}/approve-for-payment`,
      {},
    );
  }

  registerPayment(invoiceId: number, request: PaymentRequest): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(
      `${this.invoicesUrl}/${invoiceId}/payments`,
      request,
    );
  }

  cancelPayment(paymentId: number): Observable<PaymentResponse> {
    return this.http.post<PaymentResponse>(
      `${this.paymentsUrl}/${paymentId}/cancel`,
      {},
    );
  }
}
