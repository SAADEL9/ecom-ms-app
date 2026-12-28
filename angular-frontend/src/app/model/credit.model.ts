export type CreditStatus = 'EN_ATTENTE' | 'ACCEPTEE' | 'REFUSEE';

export interface CreditRequest {
  reference: string;
  customerId: string;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  channel: 'ANGULAR' | 'TELEGRAM' | 'DISCORD';
  createdAt: string;
  decidedAt?: string;
  decisionReason?: string;
}

export interface CreditNotification {
  eventId: string;
  reference: string;
  status: CreditStatus;
  reason?: string;
  decidedAt: string;
}

export interface CreditStats {
  pending: number;
  accepted: number;
  refused: number;
  total: number;
  averageDecisionSeconds: number | null;
}
