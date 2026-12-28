import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CreditService } from './credit.service';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/CREDIT-SERVICE/credits`;

describe('CreditService', () => {
  let service: CreditService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(CreditService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('creates a request via POST /credits', () => {
    service.create(5000, 24).subscribe();
    const req = http.expectOne(BASE);
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual({ amount: 5000, durationMonths: 24 });
    req.flush({});
  });

  it('sends the decision via PUT /credits/{ref}/decision', () => {
    service.decide('CR-1', false, 'too risky').subscribe();
    const req = http.expectOne(`${BASE}/CR-1/decision`);
    expect(req.request.method).toBe('PUT');
    expect(req.request.body).toEqual({ accepted: false, reason: 'too risky' });
    req.flush({});
  });

  it('forwards optional from/to to /stats', () => {
    service.stats('2026-01-01', '2026-12-31').subscribe();
    const req = http.expectOne((r) => r.url === `${BASE}/stats`);
    expect(req.request.params.get('from')).toBe('2026-01-01');
    expect(req.request.params.get('to')).toBe('2026-12-31');
    req.flush({});
  });

  it('loads notifications from /notifications', () => {
    service.notifications().subscribe();
    const req = http.expectOne(`${GATEWAY_URL}/CREDIT-SERVICE/notifications`);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });
});
