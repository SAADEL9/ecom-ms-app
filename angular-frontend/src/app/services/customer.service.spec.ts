import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CustomerService } from './customer.service';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/CUSTOMER-SERVICE/customers`;

describe('CustomerService', () => {
  let service: CustomerService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CustomerService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists customers', () => {
    service.all().subscribe();
    const req = http.expectOne(BASE);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('reads the current client customer from /customers/me', () => {
    service.me().subscribe();
    const req = http.expectOne(`${BASE}/me`);
    expect(req.request.method).toBe('GET');
    req.flush({ id: 1, name: 'A', email: 'a@test' });
  });

  it('creates a customer', () => {
    service.create({ name: 'A', email: 'a@test' }).subscribe();
    const req = http.expectOne(BASE);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ name: 'A', email: 'a@test' });
    req.flush({ id: 2, name: 'A', email: 'a@test' });
  });

  it('links a Keycloak sub to a customer', () => {
    service.linkKeycloakSub(2, 'sub-2').subscribe();
    const req = http.expectOne(`${BASE}/2/keycloak-sub`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ keycloakSub: 'sub-2' });
    req.flush({ id: 2, name: 'A', email: 'a@test', keycloakSub: 'sub-2' });
  });
});
