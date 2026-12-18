import { Injectable } from '@angular/core';
import Keycloak from 'keycloak-js';

@Injectable({ providedIn: 'root' })
export class KeycloakService {
  private kc = new Keycloak({
    url: 'http://localhost:8180',
    realm: 'ebank-app-realm',
    clientId: 'ebank-angular',
  });

  /** Called once at startup: redirects to Keycloak if not logged in. */
  async init(): Promise<void> {
    await this.kc.init({
      onLoad: 'login-required',
      pkceMethod: 'S256',
      checkLoginIframe: false,
    });
  }

  /** Returns a fresh token (refreshes it if it expires in < 30s). */
  async getToken(): Promise<string | undefined> {
    try {
      await this.kc.updateToken(30);
    } catch {
      await this.kc.login();
    }
    return this.kc.token;
  }

  get username(): string {
    return (this.kc.tokenParsed?.['preferred_username'] as string) ?? '';
  }

  get roles(): string[] {
    return (this.kc.tokenParsed?.['realm_access'] as any)?.roles ?? [];
  }

  hasRole(role: string): boolean {
    return this.roles.includes(role);
  }

  logout(): void {
    this.kc.logout({ redirectUri: window.location.origin });
  }
}
