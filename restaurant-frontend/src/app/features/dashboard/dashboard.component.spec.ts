import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { DashboardModule } from './dashboard.module';
import { DashboardComponent } from './dashboard.component';
import { environment } from '../../../environments/environment';
import { toIsoDateString } from '../../core/utils/date-time-helper';
import { RouterModule } from '@angular/router';

describe('DashboardComponent', () => {
  let httpMock: HttpTestingController;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [DashboardModule, RouterModule.forRoot([])],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    }).compileComponents();

    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => {
    httpMock.verify();
  });

  it('should compute KPIs and occupancy from backend API responses', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    const component = fixture.componentInstance;
    const today = toIsoDateString();

    fixture.detectChanges();

    httpMock.expectOne(`${environment.apiBaseUrl}/reservations`).flush([
      {
        reservationId: 1,
        reservationCode: 'R-1',
        customer: { customerId: 1, customerName: 'Asha' },
        diningTable: { tableId: 1, tableNumber: 1, sectionName: 'Main' },
        reservationDate: today,
        startTime: '00:00:00',
        endTime: '23:59:00',
        guestCount: 2,
        status: 'CHECKED_IN',
      },
      {
        reservationId: 2,
        reservationCode: 'R-2',
        customer: {
          customerId: 1,
          customerName: 'Asha',
          email: 'asha@example.org',
          emailNotificationsEnabled: true,
        },
        diningTable: { tableId: 2, tableNumber: 2, sectionName: 'Main' },
        reservationDate: '2035-06-15',
        startTime: '18:00:00',
        endTime: '20:00:00',
        guestCount: 4,
        status: 'CONFIRMED',
      },
      {
        reservationId: 3,
        reservationCode: 'R-3',
        customer: { customerId: 1, customerName: 'Asha' },
        diningTable: { tableId: 2, tableNumber: 2, sectionName: 'Main' },
        reservationDate: '2020-01-01',
        startTime: '12:00:00',
        endTime: '14:00:00',
        guestCount: 2,
        status: 'CANCELLED',
      },
    ]);

    httpMock.expectOne(`${environment.apiBaseUrl}/dining-tables`).flush([
      { tableId: 1, tableNumber: 1, seatingCapacity: 4, sectionName: 'Main', tableStatus: 'AVAILABLE' },
      { tableId: 2, tableNumber: 2, seatingCapacity: 4, sectionName: 'Main', tableStatus: 'AVAILABLE' },
      { tableId: 3, tableNumber: 3, seatingCapacity: 2, sectionName: 'Patio', tableStatus: 'MAINTENANCE' },
    ]);

    httpMock.expectOne(`${environment.apiBaseUrl}/menu-categories`).flush([
      { categoryId: 1, categoryName: 'Starters', active: true },
      { categoryId: 2, categoryName: 'Seasonal', active: false },
    ]);

    httpMock.expectOne(`${environment.apiBaseUrl}/menu-items`).flush([
      {
        itemId: 1,
        itemName: 'Soup',
        category: { categoryId: 1 },
        price: 120,
        availabilityStatus: 'AVAILABLE',
      },
    ]);

    httpMock.expectOne(`${environment.apiBaseUrl}/customers`).flush([
      { customerId: 1, customerName: 'Asha', phone: '9876543210' },
    ]);

    httpMock.expectOne(`${environment.apiBaseUrl}/reservations/notifications/status`).flush({
      enabled: true,
      smtpConfigured: true,
      leadMinutes: 120,
      checkIntervalMs: 60000,
      fromAddress: 'no-reply@dineflow.local',
    });

    expect(component.totalReservations).toBe(3);
    expect(component.todayReservations.length).toBe(1);
    expect(component.confirmedCount).toBe(1);
    expect(component.checkedInCount).toBe(1);
    expect(component.cancelledCount).toBe(1);
    expect(component.occupiedTablesCount).toBe(1);
    expect(component.availableTablesCount).toBe(1);
    expect(component.maintenanceTablesCount).toBe(1);
    expect(component.occupancyPercent).toBe(50);
    expect(component.activeCategoriesCount).toBe(1);
    expect(component.availableMenuItemsCount).toBe(1);
    expect(component.totalCustomers).toBe(1);
    expect(component.remindersSentCount).toBe(0);
    expect(component.upcomingUnsentCount).toBe(1);
    expect(component.upcomingUnreachableCount).toBe(0);
    expect(component.autoReminderLabel).toBe('Active');
  });
});
