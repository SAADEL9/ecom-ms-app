import { Component, DestroyRef, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { CreditService } from '../credit/credit.service';
import { CreditNotification } from '../model/credit.model';

const POLL_INTERVAL_MS = 3000;

@Component({
  selector: 'app-notifications-bell',
  imports: [DatePipe],
  templateUrl: './notifications-bell.html',
  styleUrl: './notifications-bell.css',
})
export class NotificationsBell {
  private credit = inject(CreditService);
  private destroyRef = inject(DestroyRef);

  notifications = signal<CreditNotification[]>([]);
  open = signal(false);
  error = signal<string | null>(null);

  constructor() {
    this.refresh();
    const timer = setInterval(() => this.refresh(), POLL_INTERVAL_MS);
    this.destroyRef.onDestroy(() => clearInterval(timer));
  }

  refresh(): void {
    this.credit.notifications().subscribe({
      next: (items) => {
        this.error.set(null);
        // One notification per decision event, even if the same event is delivered more than once.
        const unique = new Map<string, CreditNotification>();
        for (const item of items) {
          if (!unique.has(item.eventId)) {
            unique.set(item.eventId, item);
          }
        }
        this.notifications.set(
          [...unique.values()].sort((a, b) => b.decidedAt.localeCompare(a.decidedAt)),
        );
      },
      error: (e) => this.error.set(e.error?.message ?? e.statusText),
    });
  }

  toggle(): void {
    this.open.update((value) => !value);
  }
}
