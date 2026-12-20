import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { CreditService } from '../credit/credit.service';
import { CreditStats } from '../model/credit.model';

@Component({
  selector: 'app-dashboard',
  imports: [DecimalPipe],
  templateUrl: './dashboard.html',
})
export class Dashboard {
  private credit = inject(CreditService);

  stats = signal<CreditStats | null>(null);
  error = signal<string | null>(null);
  from = signal('');
  to = signal('');

  constructor() {
    this.load();
  }

  load() {
    this.error.set(null);
    this.credit.stats(this.from() || undefined, this.to() || undefined).subscribe({
      next: (s) => this.stats.set(s),
      error: (e) => this.error.set(e.error?.message ?? e.statusText),
    });
  }
}
