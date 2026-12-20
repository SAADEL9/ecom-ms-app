import { Component, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditService } from './credit.service';
import { CreditRequest } from '../model/credit.model';

@Component({
  selector: 'app-my-requests',
  imports: [DatePipe],
  templateUrl: './my-requests.html',
})
export class MyRequests {
  private credit = inject(CreditService);

  requests = signal<CreditRequest[] | null>(null);
  error = signal<string | null>(null);

  constructor() {
    this.load();
  }

  load() {
    this.error.set(null);
    this.credit.mine().subscribe({
      next: (r) => this.requests.set(r),
      error: (e) => this.error.set(e.error?.message ?? e.statusText),
    });
  }
}
