import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { EbankService } from './ebank.service';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/EBANK-SERVICE`;

describe('EbankService', () => {
  let service: EbankService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(EbankService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('loads accounts', () => {
    service.accounts().subscribe();
    const req = http.expectOne(`${BASE}/accounts`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('creates an account via POST /accounts', () => {
    service.createAccount({ balance: 500, type: 'SAVINGS', customerId: 2 }).subscribe();
    const req = http.expectOne(`${BASE}/accounts`);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ balance: 500, type: 'SAVINGS', customerId: 2 });
    req.flush({ id: 'acc-new', balance: 500, type: 'SAVINGS', customerId: 2 });
  });

  it('loads operations for an account', () => {
    service.operations('acc-1').subscribe();
    const req = http.expectOne((r) => r.url === `${BASE}/operations`);
    expect(req.request.method).toBe('GET');
    expect(req.request.params.get('accountId')).toBe('acc-1');
    req.flush([]);
  });
});
