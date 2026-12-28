import { inject, Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { GATEWAY_URL } from '../api';
import { DiscordLinkCode, DiscordLinkStatus } from '../model/discord-link.model';

const BASE = `${GATEWAY_URL}/api/discord`;

@Injectable({ providedIn: 'root' })
export class DiscordLinkService {
  private http = inject(HttpClient);

  status() {
    return this.http.get<DiscordLinkStatus>(`${BASE}/link`);
  }

  createCode() {
    return this.http.post<DiscordLinkCode>(`${BASE}/link-code`, {});
  }

  unlink() {
    return this.http.delete<void>(`${BASE}/link`);
  }
}
