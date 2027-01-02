import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { StatementService } from './statement.service';
import { GATEWAY_URL } from '../api';

const BASE = `${GATEWAY_URL}/RELEVE-SERVICE/statements`;

describe('StatementService', () => {
  let service: StatementService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(StatementService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  it('lists the current client statements', () => {
    service.mine().subscribe();
    const req = http.expectOne(BASE);
    expect(req.request.method).toBe('GET');
    req.flush([]);
  });

  it('loads a statement detail', () => {
    service.detail(7).subscribe();
    const req = http.expectOne(`${BASE}/7`);
    expect(req.request.method).toBe('GET');
    req.flush({});
  });

  it('downloads a statement PDF as a blob', () => {
    service.pdf(7).subscribe();
    const req = http.expectOne(`${BASE}/7/pdf`);
    expect(req.request.method).toBe('GET');
    expect(req.request.responseType).toBe('blob');
    req.flush(new Blob(['%PDF'], { type: 'application/pdf' }));
  });
});
