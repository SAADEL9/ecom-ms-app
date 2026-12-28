import { Component, inject, OnInit } from '@angular/core';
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

  accounts$: Observable<AccountListState> = this.http.get<Account[]>
  (`${GATEWAY_URL}/EBANK-SERVICE/accounts`)
    .pipe(
      map(resp => {
        return { accounts: resp, status: RequestStatus.SUCCESS };
      }),
      catchError((err, caught) => {
        return of({ status: RequestStatus.ERROR, errorMessage: err.statusText });
      })
    );

  discordStatus: DiscordLinkStatus | null = null;
  linkCode: DiscordLinkCode | null = null;
  discordError = '';
  discordBusy = false;

  ngOnInit(): void {
    if (this.keycloak.hasRole('CLIENT')) {
      this.loadDiscordStatus();
    }
  }

  loadDiscordStatus(): void {
    this.discordLink.status().subscribe({
      next: status => (this.discordStatus = status),
      error: () => (this.discordError = 'Unable to load Discord link status.'),
    });
  }

  createLinkCode(): void {
    this.discordBusy = true;
    this.discordError = '';
    this.linkCode = null;
    this.discordLink.createCode().subscribe({
      next: code => {
        this.linkCode = code;
        this.discordBusy = false;
      },
      error: err => {
        this.discordError = err.status === 409
          ? 'Your account is already linked. Unlink Discord first.'
          : 'Unable to generate a link code.';
        this.discordBusy = false;
      },
    });
  }

  unlinkDiscord(): void {
    this.discordBusy = true;
    this.discordError = '';
    this.discordLink.unlink().subscribe({
      next: () => {
        this.discordStatus = { linked: false, discordUserId: null };
        this.linkCode = null;
        this.discordBusy = false;
      },
      error: () => {
        this.discordError = 'Unable to unlink Discord account.';
        this.discordBusy = false;
      },
    });
  }
}
