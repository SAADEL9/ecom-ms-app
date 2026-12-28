import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AdvisorCustomers } from './advisor-customers';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/CUSTOMER-SERVICE/customers`;

describe('AdvisorCustomers', () => {
  let fixture: ComponentFixture<AdvisorCustomers>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [AdvisorCustomers],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(AdvisorCustomers);
    fixture.detectChanges();
  });

  afterEach(() => http.verify());

  function findButton(label: string): HTMLButtonElement {
    return Array.from(
      fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.trim() === label)!;
  }

  it('links a Keycloak sub to a customer', () => {
    const list = http.expectOne(BASE);
    expect(list.request.method).toBe('GET');
    list.flush([{ id: 1, name: 'Alice', email: 'alice@test', keycloakSub: null }]);
    fixture.detectChanges();

    findButton('Link Keycloak').click();
    fixture.detectChanges();

    const input = fixture.nativeElement.querySelector('input[placeholder="Keycloak sub"]') as HTMLInputElement;
    input.value = 'sub-1';
    findButton('Save').click();

    const link = http.expectOne(`${BASE}/1/keycloak-sub`);
    expect(link.request.method).toBe('PUT');
    expect(link.request.body).toEqual({ keycloakSub: 'sub-1' });
    link.flush({ id: 1, name: 'Alice', email: 'alice@test', keycloakSub: 'sub-1' });

    const refresh = http.expectOne(BASE);
    refresh.flush([{ id: 1, name: 'Alice', email: 'alice@test', keycloakSub: 'sub-1' }]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('sub-1');
    expect(fixture.nativeElement.textContent).toContain('Change link');
  });

  it('creates a customer without an optional Keycloak sub', () => {
    http.expectOne(BASE).flush([]);
    fixture.componentInstance.form.setValue({ name: 'Bob', email: 'bob@test', keycloakSub: '  ' });
    fixture.detectChanges();

    findButton('Create').click();

    const create = http.expectOne(BASE);
    expect(create.request.method).toBe('POST');
    expect(create.request.body).toEqual({ name: 'Bob', email: 'bob@test' });
    create.flush({ id: 2, name: 'Bob', email: 'bob@test' });
    http.expectOne(BASE).flush([{ id: 2, name: 'Bob', email: 'bob@test' }]);
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Bob');
  });
});
