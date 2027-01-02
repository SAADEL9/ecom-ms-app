import { Component, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { StatementService } from '../services/statement.service';
import {
  StatementAccountGroup,
  StatementDetail,
  StatementSummary,
} from '../model/statement.model';

function errorText(err: any, fallback: string): string {
  return err?.error?.message ?? fallback;
}

@Component({
  selector: 'app-statements',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './statements.html',
})
export class Statements {
  private statementService = inject(StatementService);

  statements = signal<StatementSummary[] | null>(null);
  error = signal('');
  groups = computed<StatementAccountGroup[]>(() => {
    const byAccount = new Map<string, StatementSummary[]>();
    for (const statement of this.statements() ?? []) {
      const list = byAccount.get(statement.accountId) ?? [];
      list.push(statement);
      byAccount.set(statement.accountId, list);
    }
    return Array.from(byAccount.entries())
      .map(([accountId, list]) => ({
        accountId,
        statements: [...list].sort((a, b) => b.month.localeCompare(a.month)),
      }))
      .sort((a, b) => a.accountId.localeCompare(b.accountId));
  });

  selectedId = signal<number | null>(null);
  detail = signal<StatementDetail | null>(null);
  detailLoading = signal(false);
  detailError = signal('');
  pdfLoading = signal(false);
  pdfError = signal('');

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set('');
    this.statements.set(null);
    this.statementService.mine().subscribe({
      next: list => this.statements.set(list),
      error: err => this.error.set(errorText(err, 'Impossible de charger les relevés.')),
    });
  }

  select(id: number): void {
    this.selectedId.set(id);
    this.detail.set(null);
    this.detailError.set('');
    this.pdfError.set('');
    this.detailLoading.set(true);
    this.statementService.detail(id).subscribe({
      next: detail => {
        if (this.selectedId() === id) {
          this.detail.set(detail);
          this.detailLoading.set(false);
        }
      },
      error: err => {
        if (this.selectedId() === id) {
          this.detailError.set(errorText(err, 'Impossible de charger le détail du relevé.'));
          this.detailLoading.set(false);
        }
      },
    });
  }

  closeDetail(): void {
    this.selectedId.set(null);
    this.detail.set(null);
    this.detailError.set('');
    this.detailLoading.set(false);
    this.pdfError.set('');
  }

  downloadPdf(id: number): void {
    this.pdfLoading.set(true);
    this.pdfError.set('');
    this.statementService.pdf(id).subscribe({
      next: blob => {
        const detail = this.detail();
        const filename = detail
          ? `releve-${detail.month}-${detail.accountId}.pdf`
          : `releve-${id}.pdf`;
        const url = URL.createObjectURL(blob);
        const link = document.createElement('a');
        link.href = url;
        link.download = filename;
        link.click();
        URL.revokeObjectURL(url);
        this.pdfLoading.set(false);
      },
      error: () => {
        this.pdfLoading.set(false);
        this.pdfError.set('Téléchargement du PDF impossible.');
      },
    });
  }
}
