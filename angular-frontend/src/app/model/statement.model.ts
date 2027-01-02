export type StatementOperationType = 'DEBIT' | 'CREDIT';

export interface StatementSummary {
  id: number;
  accountId: string;
  month: string;
  openingBalance: number;
  closingBalance: number;
  totalCredits: number;
  totalDebits: number;
  createdAt: string;
}

export interface StatementOperation {
  id: number;
  operationId: number;
  type: StatementOperationType;
  amount: number;
  operationDate: string;
}

export interface StatementDetail extends StatementSummary {
  operations: StatementOperation[];
}

export interface StatementAccountGroup {
  accountId: string;
  statements: StatementSummary[];
}
