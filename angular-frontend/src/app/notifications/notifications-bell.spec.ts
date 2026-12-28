import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { NotificationsBell } from './notifications-bell';
import { GATEWAY_URL } from '../api';

const URL = `${GATEWAY_URL}/CREDIT-SERVICE/notifications`;

describe('NotificationsBell', () => {
  let fixture: ComponentFixture<NotificationsBell>;
  let http: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [NotificationsBell],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(NotificationsBell);
    fixture.detectChanges();
  });

  afterEach(() => {
    fixture.destroy();
    http.verify();
  });

  it('shows a single notification when the same event is received multiple times', () => {
    const event = {
      eventId: 'evt-1',
      reference: 'CR-1',
      status: 'ACCEPTEE',
      reason: 'approved',
      decidedAt: '2026-12-28T12:00:00Z',
    };
    http.expectOne(URL).flush([event, event, { ...event }]);
    fixture.detectChanges();

    const button = fixture.nativeElement.querySelector('button[aria-label="Notifications"]') as HTMLButtonElement;
    expect(button.textContent).toContain('1');
    button.click();
    fixture.detectChanges();

    const items = fixture.nativeElement.querySelectorAll('.notification-item');
    expect(items.length).toBe(1);
    expect(items[0].textContent).toContain('CR-1');
    expect(items[0].textContent).toContain('Accepted');
  });

  it('shows refused decisions with their reason', () => {
    http.expectOne(URL).flush([
      {
        eventId: 'evt-2',
        reference: 'CR-2',
        status: 'REFUSEE',
        reason: 'too risky',
        decidedAt: '2026-12-28T13:00:00Z',
      },
    ]);
    fixture.detectChanges();

    (fixture.nativeElement.querySelector('button[aria-label="Notifications"]') as HTMLButtonElement).click();
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('CR-2');
    expect(fixture.nativeElement.textContent).toContain('too risky');
  });
});
