import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { Statements } from './statements';
import { GATEWAY_URL } from '../api';
import { StatementDetail, StatementSummary } from '../model/statement.model';

const BASE = `${GATEWAY_URL}/RELEVE-SERVICE/statements`;

const SUMMARY: StatementSummary[] = [
  {
    id: 1,
    accountId: 'acc-1',
    month: '2026-11',
    openingBalance: 620,
    closingBalance: 749.25,
    totalCredits: 250,
    totalDebits: 120.75,
    createdAt: '2026-12-01T10:00:00Z',
  },
  {
    id: 2,
    accountId: 'acc-1',
    month: '2026-10',
    openingBalance: 500,
    closingBalance: 620,
    totalCredits: 120,
    totalDebits: 0,
    createdAt: '2026-11-01T10:00:00Z',
  },
  {
    id: 3,
    accountId: 'acc-2',
    month: '2026-11',
    openingBalance: 950,
    closingBalance: 1124.25,
    totalCredits: 300,
    totalDebits: 125.75,
    createdAt: '2026-12-01T10:00:00Z',
  },
];

const DETAIL: StatementDetail = {
  ...SUMMARY[0],
  operations: [
    {
      id: 10,
      operationId: 100,
      type: 'CREDIT',
      amount: 250,
      operationDate: '2026-11-05T09:30:00Z',
    },
    {
      id: 11,
      operationId: 101,
      type: 'DEBIT',
      amount: 80.5,
      operationDate: '2026-11-12T14:15:00Z',
    },
  ],
};

describe('Statements', () => {
  let fixture: ComponentFixture<Statements>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Statements],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(Statements);
    fixture.detectChanges();
  });

  afterEach(() => {
    http.verify();
    vi.restoreAllMocks();
  });

  async function loadList(): Promise<void> {
    http.expectOne((r) => r.url === BASE && r.method === 'GET').flush(SUMMARY);
    fixture.detectChanges();
    await fixture.whenStable();
  }

  it('groups statements by account and month with French labels', async () => {
    await loadList();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Mes relevés');
    expect(text).toContain('Solde d\'ouverture');
    expect(text).toContain('Solde de clôture');
    expect(text).toContain('acc-1');
    expect(text).toContain('acc-2');

    const cards = fixture.nativeElement.querySelectorAll('.card') as NodeListOf<HTMLElement>;
    expect(cards.length).toBe(2);
    const accountOneRows = cards[0].querySelectorAll('tbody tr');
    expect(accountOneRows.length).toBe(2);
    expect(accountOneRows[0].textContent).toContain('2026-11');
    expect(accountOneRows[1].textContent).toContain('2026-10');
    expect(cards[0].textContent).toContain('749.25');
    expect(cards[0].textContent).toContain('120.75');
  });

  it('shows detail totals and operations after selecting a statement', async () => {
    await loadList();

    const viewButton = Array.from(
      fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.includes('Voir'))!;
    viewButton.click();

    const detailRequest = http.expectOne(`${BASE}/1`);
    expect(detailRequest.request.method).toBe('GET');
    detailRequest.flush(DETAIL);
    fixture.detectChanges();

    const text = fixture.nativeElement.textContent as string;
    expect(text).toContain('Détail du relevé');
    expect(text).toContain('Solde d\'ouverture');
    expect(text).toContain('Total crédits');
    expect(text).toContain('Total débits');
    expect(text).toContain('Solde de clôture');
    expect(text).toContain('05/11/2026');
    expect(text).toContain('Crédit');
    expect(text).toContain('Débit');
    expect(text).toContain('80.50');
    expect(text).toContain('Télécharger le PDF');
  });

  it('downloads the selected statement PDF', async () => {
    const createObjectURL = vi.fn(() => 'blob:statement');
    const revokeObjectURL = vi.fn();
    URL.createObjectURL = createObjectURL;
    URL.revokeObjectURL = revokeObjectURL;
    const click = vi.spyOn(HTMLAnchorElement.prototype, 'click').mockImplementation(() => {});

    await loadList();
    fixture.componentInstance.select(1);
    http.expectOne(`${BASE}/1`).flush(DETAIL);
    fixture.detectChanges();

    const pdfButton = Array.from(
      fixture.nativeElement.querySelectorAll('button') as NodeListOf<HTMLButtonElement>,
    ).find((b) => b.textContent?.includes('Télécharger le PDF'))!;
    pdfButton.click();

    const pdfRequest = http.expectOne(`${BASE}/1/pdf`);
    expect(pdfRequest.request.method).toBe('GET');
    expect(pdfRequest.request.responseType).toBe('blob');
    pdfRequest.flush(new Blob(['%PDF'], { type: 'application/pdf' }));
    fixture.detectChanges();

    expect(createObjectURL).toHaveBeenCalled();
    expect(revokeObjectURL).toHaveBeenCalledWith('blob:statement');
    expect(click).toHaveBeenCalled();
    expect(fixture.nativeElement.textContent).not.toContain('Téléchargement du PDF impossible');
  });

  it('shows an empty state and a French error when loading fails', async () => {
    http.expectOne(BASE).flush(
      { message: 'Service indisponible' },
      { status: 503, statusText: 'Service Unavailable' },
    );
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Service indisponible');
  });
});
