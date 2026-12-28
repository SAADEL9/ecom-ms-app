import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { DiscordLinkService } from './discord-link.service';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/api/discord`;

describe('DiscordLinkService', () => {
  let service: DiscordLinkService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(DiscordLinkService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('reads status from GET /link', () => {
    service.status().subscribe();
    const req = http.expectOne(`${BASE}/link`);
    expect(req.request.method).toBe('GET');
    req.flush({ linked: false, discordUserId: null });
  });

  it('requests a code via POST /link-code', () => {
    service.createCode().subscribe();
    const req = http.expectOne(`${BASE}/link-code`);
    expect(req.request.method).toBe('POST');
    req.flush({ code: 'CODE', expiresAt: '2026-12-28T12:05:00Z' });
  });

  it('unlinks via DELETE /link', () => {
    service.unlink().subscribe();
    const req = http.expectOne(`${BASE}/link`);
    expect(req.request.method).toBe('DELETE');
    req.flush(null);
  });
});
