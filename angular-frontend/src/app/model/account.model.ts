export interface Account {
  id?: string,
  balance?: number,
  type?: string,
  createdAt?: string,
  customerId?: number,
}

export type OperationType = 'DEBIT' | 'CREDIT';

export interface AccountOperation {
  id: number;
  accountId: string;
  type: OperationType;
  amount: number;
  createdAt: string;
}

export enum RequestStatus {
  SUCCESS, ERROR
}
export interface AccountListState {
  accounts?: Account[],
  status?: RequestStatus,
  errorMessage?: string
}
