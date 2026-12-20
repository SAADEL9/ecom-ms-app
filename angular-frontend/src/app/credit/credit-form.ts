import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditService } from './credit.service';
import { CreditRequest } from '../model/credit.model';

@Component({
  selector: 'app-credit-form',
  imports: [ReactiveFormsModule, RouterLink],
  templateUrl: './credit-form.html',
})
export class CreditForm {
  private credit = inject(CreditService);
  private fb = inject(FormBuilder);

  form = this.fb.nonNullable.group({
    amount: [1000, [Validators.required, Validators.min(1)]],
    durationMonths: [12, [Validators.required, Validators.min(1), Validators.max(360)]],
  });
  submitting = signal(false);
  result = signal<CreditRequest | null>(null);
  error = signal<string | null>(null);

  submit() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.submitting.set(true);
    this.result.set(null);
    this.error.set(null);
    const { amount, durationMonths } = this.form.getRawValue();
    this.credit.create(amount, durationMonths).subscribe({
      next: (r) => {
        this.result.set(r);
        this.submitting.set(false);
      },
      error: (e) => {
        this.error.set(e.error?.message ?? e.statusText);
        this.submitting.set(false);
      },
    });
  }
}
