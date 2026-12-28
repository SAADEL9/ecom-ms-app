import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CustomerService } from '../services/customer.service';
import { Customer } from '../model/customer.model';

function errorText(err: any): string {
  return err?.error?.message ?? err?.statusText ?? 'Request failed';
}

@Component({
  selector: 'app-advisor-customers',
  imports: [ReactiveFormsModule],
  templateUrl: './advisor-customers.html',
})
export class AdvisorCustomers {
  private customers = inject(CustomerService);
  private fb = inject(FormBuilder);

  rows = signal<Customer[] | null>(null);
  error = signal<string | null>(null);
  message = signal<string | null>(null);
  creating = signal(false);

  form = this.fb.nonNullable.group({
    name: ['', Validators.required],
    email: ['', [Validators.required, Validators.email]],
    keycloakSub: [''],
  });

  linkingId = signal<number | null>(null);
  linkError = signal('');
  savingLink = signal(false);

  constructor() {
    this.load();
  }

  load(): void {
    this.error.set(null);
    this.customers.all().subscribe({
      next: rows => this.rows.set(rows),
      error: err => this.error.set(errorText(err)),
    });
  }

  create(): void {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const { name, email, keycloakSub } = this.form.getRawValue();
    const payload: { name: string; email: string; keycloakSub?: string } = {
      name: name.trim(),
      email: email.trim(),
    };
    if (keycloakSub.trim()) {
      payload.keycloakSub = keycloakSub.trim();
    }
    this.creating.set(true);
    this.error.set(null);
    this.message.set(null);
    this.customers.create(payload).subscribe({
      next: () => {
        this.creating.set(false);
        this.message.set('Customer created.');
        this.form.reset({ name: '', email: '', keycloakSub: '' });
        this.load();
      },
      error: err => {
        this.creating.set(false);
        this.error.set(errorText(err));
      },
    });
  }

  startLink(id: number): void {
    this.linkingId.set(id);
    this.linkError.set('');
  }

  cancelLink(): void {
    this.linkingId.set(null);
    this.linkError.set('');
  }

  link(id: number, keycloakSub: string): void {
    const sub = keycloakSub.trim();
    if (!sub) {
      this.linkError.set('Keycloak user id (sub) is required.');
      return;
    }
    this.savingLink.set(true);
    this.linkError.set('');
    this.error.set(null);
    this.message.set(null);
    this.customers.linkKeycloakSub(id, sub).subscribe({
      next: () => {
        this.savingLink.set(false);
        this.linkingId.set(null);
        this.message.set('Keycloak user linked.');
        this.load();
      },
      error: err => {
        this.savingLink.set(false);
        this.linkError.set(errorText(err));
      },
    });
  }
}
