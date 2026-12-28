import { inject, Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { GATEWAY_URL } from '../api';
import { CreditNotification, CreditRequest, CreditStats } from '../model/credit.model';

const BASE = `${GATEWAY_URL}/CREDIT-SERVICE/credits`;
const NOTIFICATIONS = `${GATEWAY_URL}/CREDIT-SERVICE/notifications`;

@Injectable({ providedIn: 'root' })
export class CreditService {
  private http = inject(HttpClient);

  create(amount: number, durationMonths: number) {
    return this.http.post<CreditRequest>(BASE, { amount, durationMonths });
  }

  mine() {
    return this.http.get<CreditRequest[]>(`${BASE}/my`);
  }

  all() {
    return this.http.get<CreditRequest[]>(BASE);
  }

  decide(reference: string, accepted: boolean, reason: string) {
    return this.http.put<CreditRequest>(`${BASE}/${reference}/decision`, { accepted, reason });
  }

  stats(from?: string, to?: string) {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditStats>(`${BASE}/stats`, { params });
  }

  notifications() {
    return this.http.get<CreditNotification[]>(NOTIFICATIONS);
  }
}
