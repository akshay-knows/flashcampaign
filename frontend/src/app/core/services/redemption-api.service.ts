import { HttpClient, HttpHeaders, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { CreateRedemptionRequest, Redemption } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class RedemptionApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  reserve(request: CreateRedemptionRequest, idempotencyKey: string): Observable<Redemption> {
    const headers = new HttpHeaders({ 'Idempotency-Key': idempotencyKey });
    return this.http.post<Redemption>(`${this.baseUrl}/redemptions/reservations`, request, { headers });
  }

  getReservation(code: string, customerId: string): Observable<Redemption> {
    const params = new HttpParams().set('customerId', customerId);
    return this.http.get<Redemption>(`${this.baseUrl}/redemptions/reservations/${encodeURIComponent(code)}`, { params });
  }

  confirm(code: string, orderReference: string): Observable<Redemption> {
    return this.http.post<Redemption>(`${this.baseUrl}/internal/redemptions/${encodeURIComponent(code)}/confirm`, { orderReference });
  }

  release(code: string, reason: string): Observable<Redemption> {
    return this.http.post<Redemption>(`${this.baseUrl}/internal/redemptions/${encodeURIComponent(code)}/release`, { reason });
  }
}
