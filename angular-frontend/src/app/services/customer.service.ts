import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { GATEWAY_URL } from '../api';
import { Customer } from '../model/customer.model';

const BASE = `${GATEWAY_URL}/CUSTOMER-SERVICE/customers`;

@Injectable({ providedIn: 'root' })
export class CustomerService {
  private http = inject(HttpClient);

  all() {
    return this.http.get<Customer[]>(BASE);
  }

  me() {
    return this.http.get<Customer>(`${BASE}/me`);
  }

  create(customer: { name: string; email: string; keycloakSub?: string }) {
    return this.http.post<Customer>(BASE, customer);
  }

  linkKeycloakSub(id: number, keycloakSub: string) {
    return this.http.put<Customer>(`${BASE}/${id}/keycloak-sub`, { keycloakSub });
  }
}
