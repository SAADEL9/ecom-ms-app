import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Accounts } from './accounts';
import { KeycloakService } from '../auth/keycloak.service';
import { Account } from '../model/account.model';

describe('Accounts', () => {
  let fixture: ComponentFixture<Accounts>;
  let http: HttpTestingController;

  async function setUp(
    role: 'CLIENT' | 'CONSEILLER',
    linked = true,
    accounts: Account[] = [],
  ): Promise<void> {
    await TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        {
          provide: KeycloakService,
          useValue: { hasRole: (r: string) => r === role },
        },
      ],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Accounts);
    fixture.detectChanges();

    if (role === 'CONSEILLER') {
      fixture.detectChanges();
      http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/accounts')).flush(accounts);
    } else {
      const me = http.expectOne((r) => r.url.endsWith('/CUSTOMER-SERVICE/customers/me'));
      if (linked) {
        me.flush({ id: 1, name: 'Client One', email: 'client1@ebank.test', keycloakSub: 'sub-1' });
        fixture.detectChanges();
        http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/accounts')).flush(accounts);
      } else {
        me.flush(
          { message: 'No bank customer linked to this Keycloak user' },
          { status: 404, statusText: 'Not Found' },
        );
      }
      http.expectOne((r) => r.url.endsWith('/api/discord/link'))
        .flush({ linked: false, discordUserId: null });
    }

    fixture.detectChanges();
    await fixture.whenStable();
  }

  afterEach(() => http.verify());

  it('should create', async () => {
    await setUp('CONSEILLER');
    expect(fixture.componentInstance).toBeTruthy();
  });

  it('shows the linked customer and lets a client view account operations', async () => {
    await setUp('CLIENT', true, [
      { id: 'acc-1', balance: 100, type: 'CURRENT', createdAt: '2026-12-28T10:00:00Z', customerId: 1 },
    ]);

    expect(fixture.nativeElement.textContent).toContain('Client One');
    expect(fixture.nativeElement.textContent).toContain('Customer #1');
    expect(fixture.nativeElement.textContent).toContain('acc-1');

    const operationsButton = Array.from(
      fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.includes('Operations'))!;
    operationsButton.click();

    const request = http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/operations'));
    expect(request.request.method).toBe('GET');
    expect(request.request.params.get('accountId')).toBe('acc-1');
    request.flush([
      { id: 1, accountId: 'acc-1', type: 'CREDIT', amount: 25, createdAt: '2026-12-28T11:00:00Z' },
    ]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Account operations');
    expect(fixture.nativeElement.textContent).toContain('CREDIT');
  });

  it('explains when a client is not linked to a bank customer', async () => {
    await setUp('CLIENT', false);

    expect(fixture.nativeElement.textContent).toContain('not linked to a bank customer');
    http.expectNone((r) => r.url.endsWith('/EBANK-SERVICE/accounts'));
  });

  it('lets an advisor create an account and refreshes the list', async () => {
    await setUp('CONSEILLER');
    fixture.componentInstance.accountForm.setValue({ customerId: 2, type: 'SAVINGS', balance: 500 });
    fixture.detectChanges();

    const submit = fixture.nativeElement.querySelector('form button[type="submit"]') as HTMLButtonElement;
    submit.click();

    const create = http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/accounts') && r.method === 'POST');
    expect(create.request.body).toEqual({ customerId: 2, type: 'SAVINGS', balance: 500 });
    create.flush({ id: 'acc-new', balance: 500, type: 'SAVINGS', customerId: 2 });
    fixture.detectChanges();

    http.expectOne((r) => r.url.endsWith('/EBANK-SERVICE/accounts') && r.method === 'GET')
      .flush([{ id: 'acc-new', balance: 500, type: 'SAVINGS', customerId: 2 }]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Account acc-new created.');
    expect(fixture.nativeElement.textContent).toContain('acc-new');
  });

  it('shows the /link command after a client clicks Link Discord', async () => {
    await setUp('CLIENT');
    const button = fixture.nativeElement.querySelector('button.btn-primary') as HTMLButtonElement;
    expect(button.textContent).toContain('Link Discord');

    button.click();
    const request = http.expectOne((r) => r.url.endsWith('/api/discord/link-code') && r.method === 'POST');
    request.flush({ code: 'ABCD2345EFGH6789', expiresAt: '2026-12-28T12:05:00Z' });
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('/link code:ABCD2345EFGH6789');
  });
});
