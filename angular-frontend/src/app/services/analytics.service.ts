import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { GATEWAY_URL } from '../api';

const ANALYTICS_URL = `${GATEWAY_URL}/ANALYTICS-SERVICE/analytics`;
const EBANK_URL = `${GATEWAY_URL}/EBANK-SERVICE`;

export interface AccountStats {
  accountId: string;
  operationCount: number;
  totalDebit: number;
  totalCredit: number;
}

export interface WindowStats extends AccountStats {
  windowStart: string;
  windowEnd: string;
}

export function errorMessage(err: any): string {
  return err?.error?.message ?? err?.statusText ?? err?.message ?? 'Request failed';
}

@Injectable({ providedIn: 'root' })
export class AnalyticsService {
  private http = inject(HttpClient);

  accounts() {
    return this.http.get<AccountStats[]>(`${ANALYTICS_URL}/accounts`);
  }

  windows(minutes: number) {
    return this.http.get<WindowStats[]>(`${ANALYTICS_URL}/windows`, {
      params: { minutes },
    });
  }

  generateDemo(count = 20) {
    return this.http.post(`${EBANK_URL}/operations/demo`, null, {
      params: { count },
    });
  }
}
