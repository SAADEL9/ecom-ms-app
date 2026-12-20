import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditService } from '../credit/credit.service';
import { CreditRequest } from '../model/credit.model';

@Component({
  selector: 'app-advisor-requests',
  imports: [DatePipe],
  templateUrl: './advisor-requests.html',
})
export class AdvisorRequests {
  private credit = inject(CreditService);

  requests = signal<CreditRequest[] | null>(null);
  error = signal<string | null>(null);
  /** Reference of the row currently being refused (shows the reason input). */
  refusing = signal<string | null>(null);

  constructor() {
    this.load();
  }

  load() {
    this.error.set(null);
    this.credit.all().subscribe({
      next: (r) => this.requests.set(r),
      error: (e) => this.error.set(e.error?.message ?? e.statusText),
    });
  }

  accept(reference: string) {
    this.decide(reference, true, '');
  }

  refuse(reference: string, reason: string) {
    if (!reason.trim()) {
      this.error.set('A reason is required to refuse a request.');
      return;
    }
    this.decide(reference, false, reason.trim());
  }

  private decide(reference: string, accepted: boolean, reason: string) {
    this.error.set(null);
    this.credit.decide(reference, accepted, reason).subscribe({
      next: () => {
        this.refusing.set(null);
        this.load();
      },
      error: (e) => this.error.set(e.error?.message ?? e.statusText),
    });
  }
}
