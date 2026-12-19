import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
import { RouterModule } from '@angular/router';
import { ReservationsModule } from './reservations.module';
import { ReservationAvailabilityComponent } from './reservation-availability.component';
import { environment } from '../../../environments/environment';

describe('ReservationAvailabilityComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [ReservationsModule, RouterModule.forRoot([])],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('ignores availability results after the search criteria change', () => {
    const component = TestBed.createComponent(
      ReservationAvailabilityComponent,
    ).componentInstance;
    component.form.patchValue({
      reservationDate: '2035-06-15',
      startTime: '18:00',
      endTime: '20:00',
      guestCount: 2,
    });

    component.search();
    const request = httpMock.expectOne(
      (candidate) =>
        candidate.url === `${environment.apiBaseUrl}/reservations/availability` &&
        candidate.params.get('reservationDate') === '2035-06-15' &&
        candidate.params.get('startTime') === '18:00' &&
        candidate.params.get('endTime') === '20:00' &&
        candidate.params.get('guestCount') === '2',
    );

    component.form.get('reservationDate')?.setValue('2035-06-16');
    component.clearSearch();
    request.flush([
      {
        tableId: 4,
        tableNumber: 4,
        seatingCapacity: 4,
        sectionName: 'Main',
        tableStatus: 'AVAILABLE',
      },
    ]);

    expect(component.tables).toEqual([]);
    expect(component.searched).toBe(false);
    expect(component.loading).toBe(false);
  });

  it('rejects fractional guest counts before requesting availability', () => {
    const component = TestBed.createComponent(
      ReservationAvailabilityComponent,
    ).componentInstance;
    component.form.patchValue({ guestCount: 1.5 });

    component.search();

    expect(component.fieldInvalid('guestCount')).toBe(true);
    httpMock.expectNone(`${environment.apiBaseUrl}/reservations/availability`);
  });
});
