import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { GATEWAY_URL } from '../api';
import { StatementDetail, StatementSummary } from '../model/statement.model';

const BASE = `${GATEWAY_URL}/RELEVE-SERVICE/statements`;

@Injectable({ providedIn: 'root' })
export class StatementService {
  private http = inject(HttpClient);

  mine() {
    return this.http.get<StatementSummary[]>(BASE);
  }

  detail(id: number) {
    return this.http.get<StatementDetail>(`${BASE}/${id}`);
  }

  pdf(id: number) {
    return this.http.get(`${BASE}/${id}/pdf`, { responseType: 'blob' });
  }
}
