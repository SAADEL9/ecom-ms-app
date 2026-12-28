import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { GATEWAY_URL } from '../api';
import { Account, AccountOperation } from '../model/account.model';

const ACCOUNTS_URL = `${GATEWAY_URL}/EBANK-SERVICE/accounts`;
const OPERATIONS_URL = `${GATEWAY_URL}/EBANK-SERVICE/operations`;

@Injectable({ providedIn: 'root' })
export class EbankService {
  private http = inject(HttpClient);

  accounts() {
    return this.http.get<Account[]>(ACCOUNTS_URL);
  }

  createAccount(account: { balance: number; type: string; customerId: number }) {
    return this.http.post<Account>(ACCOUNTS_URL, account);
  }

  operations(accountId: string) {
    return this.http.get<AccountOperation[]>(OPERATIONS_URL, { params: { accountId } });
  }
}
