import { Component, inject, OnInit, signal } from '@angular/core';
import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Account, AccountListState, AccountOperation, RequestStatus } from '../model/account.model';
import { Customer } from '../model/customer.model';
import { catchError, map, Observable, of } from 'rxjs';
import { KeycloakService } from '../auth/keycloak.service';
import { DiscordLinkService } from '../discord/discord-link.service';
import { DiscordLinkCode, DiscordLinkStatus } from '../model/discord-link.model';
import { CustomerService } from '../services/customer.service';
import { EbankService } from '../services/ebank.service';

function errorText(err: any): string {
  return err?.error?.message ?? err?.statusText ?? 'Request failed';
}

@Component({
  imports: [
    AsyncPipe, DatePipe, DecimalPipe, ReactiveFormsModule
  ],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Accounts implements OnInit {
  protected keycloak = inject(KeycloakService);
  private discordLink = inject(DiscordLinkService);
  private customerService = inject(CustomerService);
  private ebank = inject(EbankService);
  private fb = inject(FormBuilder);

  accounts$: Observable<AccountListState> | null = null;

  accountForm = this.fb.nonNullable.group({
    customerId: [1, [Validators.required, Validators.min(1)]],
    type: ['CURRENT', Validators.required],
    balance: [0, [Validators.required, Validators.min(0)]],
  });
  creatingAccount = signal(false);
  accountMessage = signal('');
  accountError = signal('');

  linkedCustomer = signal<Customer | null>(null);
  customerLoading = signal(false);
  customerError = signal('');
  unlinked = signal(false);

  selectedAccountId = signal<string | null>(null);
  operations = signal<AccountOperation[] | null>(null);
  operationsLoading = signal(false);
  operationsError = signal('');

  discordStatus = signal<DiscordLinkStatus | null>(null);
  linkCode = signal<DiscordLinkCode | null>(null);
  discordError = signal('');
  discordBusy = signal(false);

  ngOnInit(): void {
    if (this.keycloak.hasRole('CONSEILLER')) {
      this.loadAccounts();
    } else if (this.keycloak.hasRole('CLIENT')) {
      this.loadLinkedCustomer();
      this.loadDiscordStatus();
    }
  }

  private loadAccounts(): void {
    this.accounts$ = this.ebank.accounts()
      .pipe(
        map(accounts => ({ accounts, status: RequestStatus.SUCCESS })),
        catchError((err) => of({ status: RequestStatus.ERROR, errorMessage: errorText(err) }))
      );
  }

  createAccount(): void {
    if (this.accountForm.invalid) {
      this.accountForm.markAllAsTouched();
      return;
    }
    const { customerId, type, balance } = this.accountForm.getRawValue();
    this.creatingAccount.set(true);
    this.accountMessage.set('');
    this.accountError.set('');
    this.ebank.createAccount({ customerId, type, balance }).subscribe({
      next: account => {
        this.creatingAccount.set(false);
        this.accountMessage.set(`Account ${account.id} created.`);
        this.accountForm.reset({ customerId, type, balance: 0 });
        this.loadAccounts();
      },
      error: err => {
        this.creatingAccount.set(false);
        this.accountError.set(errorText(err));
      },
    });
  }

  private loadLinkedCustomer(): void {
    this.customerLoading.set(true);
    this.customerError.set('');
    this.unlinked.set(false);
    this.customerService.me().subscribe({
      next: customer => {
        this.linkedCustomer.set(customer);
        this.customerLoading.set(false);
        this.loadAccounts();
      },
      error: err => {
        this.customerLoading.set(false);
        if (err?.status === 404) {
          this.unlinked.set(true);
        } else {
          this.customerError.set(errorText(err));
        }
      },
    });
  }

  showOperations(accountId: string): void {
    this.selectedAccountId.set(accountId);
    this.operations.set(null);
    this.operationsError.set('');
    this.operationsLoading.set(true);
    this.ebank.operations(accountId).subscribe({
      next: ops => {
        if (this.selectedAccountId() === accountId) {
          this.operations.set(ops);
          this.operationsLoading.set(false);
        }
      },
      error: err => {
        if (this.selectedAccountId() === accountId) {
          this.operationsError.set(errorText(err));
          this.operationsLoading.set(false);
        }
      },
    });
  }

  closeOperations(): void {
    this.selectedAccountId.set(null);
    this.operations.set(null);
    this.operationsError.set('');
    this.operationsLoading.set(false);
  }

  loadDiscordStatus(): void {
    this.discordLink.status().subscribe({
      next: status => this.discordStatus.set(status),
      error: () => this.discordError.set('Unable to load Discord link status.'),
    });
  }

  createLinkCode(): void {
    this.discordBusy.set(true);
    this.discordError.set('');
    this.linkCode.set(null);
    this.discordLink.createCode().subscribe({
      next: code => {
        this.linkCode.set(code);
        this.discordBusy.set(false);
      },
      error: err => {
        this.discordError.set(err.status === 409
          ? 'Your account is already linked. Unlink Discord first.'
          : 'Unable to generate a link code.');
        this.discordBusy.set(false);
      },
    });
  }

  unlinkDiscord(): void {
    this.discordBusy.set(true);
    this.discordError.set('');
    this.discordLink.unlink().subscribe({
      next: () => {
        this.discordStatus.set({ linked: false, discordUserId: null });
        this.linkCode.set(null);
        this.discordBusy.set(false);
      },
      error: () => {
        this.discordError.set('Unable to unlink Discord account.');
        this.discordBusy.set(false);
      },
    });
  }
}
