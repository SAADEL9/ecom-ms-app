import { Component, inject, OnInit, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { AsyncPipe, DatePipe, DecimalPipe } from '@angular/common';
import { Account, AccountListState, RequestStatus } from '../model/account.model';
import { catchError, map, Observable, of } from 'rxjs';
import { GATEWAY_URL } from '../api';
import { KeycloakService } from '../auth/keycloak.service';
import { DiscordLinkService } from '../discord/discord-link.service';
import { DiscordLinkCode, DiscordLinkStatus } from '../model/discord-link.model';

@Component({
  imports: [
    AsyncPipe, DatePipe, DecimalPipe
  ],
  selector: 'app-accounts',
  styleUrl: './accounts.css',
  templateUrl: './accounts.html',
})
export class Accounts implements OnInit {
  private http = inject(HttpClient);
  protected keycloak = inject(KeycloakService);
  private discordLink = inject(DiscordLinkService);

  accounts$: Observable<AccountListState> | null = null;

  discordStatus = signal<DiscordLinkStatus | null>(null);
  linkCode = signal<DiscordLinkCode | null>(null);
  discordError = signal('');
  discordBusy = signal(false);

  ngOnInit(): void {
    if (this.keycloak.hasRole('CONSEILLER')) {
      this.accounts$ = this.http.get<Account[]>
      (`${GATEWAY_URL}/EBANK-SERVICE/accounts`)
        .pipe(
          map(resp => {
            return { accounts: resp, status: RequestStatus.SUCCESS };
          }),
          catchError((err, caught) => {
            return of({ status: RequestStatus.ERROR, errorMessage: err.statusText });
          })
        );
    }
    if (this.keycloak.hasRole('CLIENT')) {
      this.loadDiscordStatus();
    }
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
