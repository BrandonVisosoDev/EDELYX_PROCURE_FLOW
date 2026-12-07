import { HttpClient, HttpParams } from '@angular/common/http';
import { inject, Injectable } from '@angular/core';
import { Observable } from 'rxjs';

import { AuditEventResponse } from '../models/audit-event.model';
import { PageResponse } from '../models/page-response.model';

@Injectable({ providedIn: 'root' })
export class AuditService {
  private readonly http = inject(HttpClient);
  private readonly apiUrl = 'http://localhost:9000/api/audit-events';

  findAll(
    page: number,
    size: number,
    entityType: string,
    entityId: number | null,
  ): Observable<PageResponse<AuditEventResponse>> {
    let params = new HttpParams()
      .set('page', page)
      .set('size', size);
    if (entityType) {
      params = params.set('entityType', entityType);
    }
    if (entityId !== null) {
      params = params.set('entityId', entityId);
    }
    return this.http.get<PageResponse<AuditEventResponse>>(this.apiUrl, { params });
  }
}
