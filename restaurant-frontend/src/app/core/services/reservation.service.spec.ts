import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ReservationService } from './reservation.service';
import { environment } from '../../../environments/environment';

describe('ReservationService', () => {
  let service: ReservationService;
  let httpMock: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(ReservationService);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('creates reservations using customer and table IDs without sending a status', () => {
    service
      .create({
        customer: { customerId: 7 },
        diningTable: { tableId: 3 },
        reservationDate: '2035-06-15',
        startTime: '18:00',
        endTime: '20:00',
        guestCount: 2,
        specialRequest: null,
      })
      .subscribe();

    const request = httpMock.expectOne(`${environment.apiBaseUrl}/reservations`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toEqual({
      customer: { customerId: 7 },
      diningTable: { tableId: 3 },
      reservationDate: '2035-06-15',
      startTime: '18:00',
      endTime: '20:00',
      guestCount: 2,
      specialRequest: null,
    });
    request.flush({ reservationId: 21, status: 'CONFIRMED' });
  });

  it('cancels through the dedicated cancellation workflow endpoint', () => {
    service.cancel(21).subscribe();

    const request = httpMock.expectOne(`${environment.apiBaseUrl}/reservations/21/cancel`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    request.flush({ reservationId: 21, status: 'CANCELLED' });
  });

  it('checks in through the dedicated check-in workflow endpoint', () => {
    service.checkIn(21).subscribe();

    const request = httpMock.expectOne(`${environment.apiBaseUrl}/reservations/21/check-in`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    request.flush({ reservationId: 21, status: 'CHECKED_IN' });
  });

  it('sends the backend availability query parameters', () => {
    service
      .checkAvailability({
        reservationDate: '2035-06-15',
        startTime: '18:00',
        endTime: '20:00',
        guestCount: 4,
      })
      .subscribe();

    const request = httpMock.expectOne(
      (candidate) =>
        candidate.url === `${environment.apiBaseUrl}/reservations/availability` &&
        candidate.params.get('reservationDate') === '2035-06-15' &&
        candidate.params.get('startTime') === '18:00' &&
        candidate.params.get('endTime') === '20:00' &&
        candidate.params.get('guestCount') === '4',
    );
    expect(request.request.method).toBe('GET');
    request.flush([]);
  });

  it('sends upcoming reminder emails through the dedicated reminder endpoint', () => {
    service.sendReminder(21).subscribe();

    const request = httpMock.expectOne(`${environment.apiBaseUrl}/reservations/21/send-reminder`);
    expect(request.request.method).toBe('POST');
    expect(request.request.body).toBeNull();
    request.flush({ reservationId: 21, status: 'CONFIRMED', reminderSentAt: '2026-12-30T10:00:00' });
  });

  it('fetches email notification configuration status', () => {
    service.getNotificationStatus().subscribe();

    const request = httpMock.expectOne(
      `${environment.apiBaseUrl}/reservations/notifications/status`,
    );
    expect(request.request.method).toBe('GET');
    request.flush({
      enabled: false,
      smtpConfigured: false,
      leadMinutes: 120,
      checkIntervalMs: 60000,
      fromAddress: 'no-reply@dineflow.local',
    });
  });
});
