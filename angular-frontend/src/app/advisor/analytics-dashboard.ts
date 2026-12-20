import { Component, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { catchError, forkJoin, of, switchMap, timer } from 'rxjs';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {
  AccountStats,
  AnalyticsService,
  WindowStats,
  errorMessage,
} from '../services/analytics.service';

@Component({
  selector: 'app-analytics-dashboard',
  imports: [DecimalPipe, DatePipe],
  template: `
    <div class="container py-4">
      <div class="d-flex justify-content-between align-items-center mb-3">
        <h2 class="mb-0">Live analytics</h2>
        <div class="d-flex align-items-center gap-3">
          @if (lastUpdated(); as updated) {
            <span class="text-muted small">Last updated: {{ updated | date: 'mediumTime' }}</span>
          }
          <button class="btn btn-primary btn-sm" (click)="generateDemo()" [disabled]="generating()">
            {{ generating() ? 'Generating…' : 'Generate demo operations' }}
          </button>
        </div>
      </div>

      @if (error()) {
        <div class="alert alert-danger">{{ error() }}</div>
      }

      <h5 class="mt-3">Cumulative per account</h5>
      @if (accounts().length === 0) {
        <p class="text-muted">No operations yet.</p>
      } @else {
        <table class="table table-sm align-middle">
          <thead>
            <tr>
              <th>Account</th>
              <th class="text-end">Operations</th>
              <th class="text-end">Total debit</th>
              <th class="text-end">Total credit</th>
            </tr>
          </thead>
          <tbody>
            @for (a of accounts(); track a.accountId) {
              <tr>
                <td class="font-monospace small">{{ a.accountId }}</td>
                <td class="text-end">{{ a.operationCount }}</td>
                <td class="text-end">{{ a.totalDebit | number: '1.2-2' }}</td>
                <td class="text-end">{{ a.totalCredit | number: '1.2-2' }}</td>
              </tr>
            }
          </tbody>
        </table>
      }

      <div class="d-flex justify-content-between align-items-center mt-4 mb-2">
        <h5 class="mb-0">Windows</h5>
        <select
          class="form-select form-select-sm w-auto"
          aria-label="Window range"
          [value]="windowMinutes()"
          (change)="windowMinutes.set(+$any($event.target).value)"
        >
          <option [value]="5">Last 5 min</option>
          <option [value]="60">Last 1 h</option>
          <option [value]="1440">Last 24 h</option>
        </select>
      </div>
      @if (windows().length === 0) {
        <p class="text-muted">No windows yet.</p>
      } @else {
        <table class="table table-sm align-middle">
          <thead>
            <tr>
              <th>Window start</th>
              <th>Window end</th>
              <th>Account</th>
              <th class="text-end">Operations</th>
              <th class="text-end">Total debit</th>
              <th class="text-end">Total credit</th>
            </tr>
          </thead>
          <tbody>
            @for (w of windows(); track w.accountId + w.windowStart) {
              <tr>
                <td>{{ w.windowStart | date: 'medium' }}</td>
                <td>{{ w.windowEnd | date: 'medium' }}</td>
                <td class="font-monospace small">{{ w.accountId }}</td>
                <td class="text-end">{{ w.operationCount }}</td>
                <td class="text-end">{{ w.totalDebit | number: '1.2-2' }}</td>
                <td class="text-end">{{ w.totalCredit | number: '1.2-2' }}</td>
              </tr>
            }
          </tbody>
        </table>
      }
    </div>
  `,
})
export class AnalyticsDashboard {
  private analytics = inject(AnalyticsService);
  private destroyRef = inject(DestroyRef);

  accounts = signal<AccountStats[]>([]);
  windows = signal<WindowStats[]>([]);
  windowMinutes = signal(60);
  lastUpdated = signal<Date | null>(null);
  error = signal<string | null>(null);
  generating = signal(false);

  constructor() {
    timer(0, 3000)
      .pipe(
        switchMap(() =>
          forkJoin({
            accounts: this.analytics.accounts(),
            windows: this.analytics.windows(this.windowMinutes()),
          }).pipe(
            catchError((err) => {
              this.error.set(errorMessage(err));
              return of(null);
            }),
          ),
        ),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((result) => {
        if (!result) return;
        this.accounts.set(result.accounts);
        this.windows.set(result.windows);
        this.lastUpdated.set(new Date());
        this.error.set(null);
      });
  }

  generateDemo() {
    this.generating.set(true);
    this.analytics.generateDemo(20).subscribe({
      next: () => this.generating.set(false),
      error: (err) => {
        this.error.set(errorMessage(err));
        this.generating.set(false);
      },
    });
  }
}
