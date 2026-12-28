import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Accounts } from './accounts';
import { KeycloakService } from '../auth/keycloak.service';

describe('Accounts', () => {
  let fixture: ComponentFixture<Accounts>;
  let http: HttpTestingController;

  async function setUp(isClient: boolean, isAdvisor = false): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: KeycloakService,
          useValue: {
            hasRole: (role: string) =>
              (isClient && role === 'CLIENT') || (isAdvisor && role === 'CONSEILLER'),
          },
        },
      ],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Accounts);
    fixture.detectChanges();
    if (isAdvisor) {
      http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/accounts')).flush([]);
    }
    if (isClient) {
      http.expectOne((r) => r.url.endsWith('/api/discord/link')).flush({ linked: false, discordUserId: null });
    }
    fixture.detectChanges();
    await fixture.whenStable();
  }

  afterEach(() => http.verify());

  it('should create', async () => {
    await setUp(false, true);
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('shows the /link command after a client clicks Link Discord', async () => {
    await setUp(true);
    const button = fixture.nativeElement.querySelector('button.btn-primary') as HTMLButtonElement;
    expect(button.textContent).toContain('Link Discord');

    button.click();
    const request = http.expectOne((r) => r.url.endsWith('/api/discord/link-code') && r.method === 'POST');
    request.flush({ code: 'ABCD2345EFGH6789', expiresAt: '2026-12-28T12:05:00Z' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('/link code:ABCD2345EFGH6789');
  });
});
