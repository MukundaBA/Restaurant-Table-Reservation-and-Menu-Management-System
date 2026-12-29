import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { catchError, forkJoin, of } from 'rxjs';
import { Customer } from '../../core/models/customer.model';
import { DiningTable } from '../../core/models/dining-table.model';
import { MenuCategory } from '../../core/models/menu-category.model';
import { MenuItem } from '../../core/models/menu-item.model';
import { NotificationStatus, Reservation } from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { CustomerService } from '../../core/services/customer.service';
import { DiningTableService } from '../../core/services/dining-table.service';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import {
  isSlotActiveNow,
  parseLocalDateTime,
  toIsoDateString,
} from '../../core/utils/date-time-helper';
import { parseApiError } from '../../core/utils/error-helper';

export interface TableOccupancyItem {
  table: DiningTable;
  liveStatus: 'AVAILABLE' | 'OCCUPIED' | 'MAINTENANCE';
  activeReservation: Reservation | null;
}

@Component({
  selector: 'app-dashboard',
  standalone: false,
  templateUrl: './dashboard.component.html',
  styleUrl: './dashboard.component.css',
})
export class DashboardComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  actionReservationId: number | null = null;
  errorMessage = '';
  lastUpdated: Date | null = null;

  categories: MenuCategory[] = [];
  menuItems: MenuItem[] = [];
  tables: DiningTable[] = [];
  customers: Customer[] = [];
  reservations: Reservation[] = [];

  // Reservation metrics
  todayReservations: Reservation[] = [];
  totalReservations = 0;
  confirmedCount = 0;
  checkedInCount = 0;
  cancelledCount = 0;

  // Table occupancy metrics
  tableItems: TableOccupancyItem[] = [];
  occupiedTablesCount = 0;
  availableTablesCount = 0;
  maintenanceTablesCount = 0;
  occupancyPercent = 0;

  // Master data metrics
  activeCategoriesCount = 0;
  availableMenuItemsCount = 0;
  totalCustomers = 0;

  // Email notification KPI metrics
  notificationStatus: NotificationStatus | null = null;
  remindersSentCount = 0;
  remindersSentTodayCount = 0;
  upcomingUnsentCount = 0;
  upcomingUnreachableCount = 0;

  // Action lists
  upcomingReservations: Reservation[] = [];
  overdueReservations: Reservation[] = [];
  maintenanceTables: DiningTable[] = [];

  constructor(
    private readonly reservationService: ReservationService,
    private readonly tableService: DiningTableService,
    private readonly categoryService: MenuCategoryService,
    private readonly menuItemService: MenuItemService,
    private readonly customerService: CustomerService,
    private readonly notification: NotificationService,
    private readonly confirmDialog: ConfirmDialogService,
  ) {}

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.loading = true;
    this.errorMessage = '';

    forkJoin({
      reservations: this.reservationService.getAll(),
      tables: this.tableService.getAll(),
      categories: this.categoryService.getAll(),
      menuItems: this.menuItemService.getAll(),
      customers: this.customerService.getAll(),
      notificationStatus: this.reservationService
        .getNotificationStatus()
        .pipe(catchError(() => of(null))),
    }).subscribe({
      next: ({ reservations, tables, categories, menuItems, customers, notificationStatus }) => {
        this.reservations = reservations;
        this.tables = [...tables].sort((a, b) => a.tableNumber - b.tableNumber);
        this.categories = categories;
        this.menuItems = menuItems;
        this.customers = customers;
        this.notificationStatus = notificationStatus;
        this.computeMetrics();
        this.lastUpdated = new Date();
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        const parsed = parseApiError(err);
        this.errorMessage = parsed.message;
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  checkIn(reservation: Reservation): void {
    if (!reservation.reservationId) {
      return;
    }
    this.actionReservationId = reservation.reservationId;
    this.reservationService.checkIn(reservation.reservationId).subscribe({
      next: () => {
        this.notification.success(
          `Reservation ${reservation.reservationCode ?? '#' + reservation.reservationId} checked in.`,
        );
        this.actionReservationId = null;
        this.cdr.markForCheck();
        this.loadDashboard();
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Check-In Failed');
        this.actionReservationId = null;
        this.cdr.markForCheck();
      },
    });
  }

  async cancel(reservation: Reservation): Promise<void> {
    if (!reservation.reservationId) {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Cancel Reservation',
      message: `Cancel reservation ${reservation.reservationCode ?? '#' + reservation.reservationId} for ${reservation.customer.customerName ?? 'this guest'}? The record will be retained as CANCELLED and the table slot will be released.`,
      confirmLabel: 'Cancel Reservation',
      variant: 'danger',
    });

    if (!confirmed) {
      return;
    }

    this.actionReservationId = reservation.reservationId;
    this.reservationService.cancel(reservation.reservationId).subscribe({
      next: () => {
        this.notification.success(
          `Reservation ${reservation.reservationCode ?? '#' + reservation.reservationId} cancelled.`,
        );
        this.actionReservationId = null;
        this.cdr.markForCheck();
        this.loadDashboard();
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Cancellation Failed');
        this.actionReservationId = null;
        this.cdr.markForCheck();
      },
    });
  }

  get totalSeatCapacity(): number {
    return this.tables.reduce((sum, t) => sum + (t.seatingCapacity || 0), 0);
  }

  private computeMetrics(): void {
    const now = new Date();
    const todayIso = toIsoDateString(now);

    this.totalReservations = this.reservations.length;
    this.todayReservations = this.reservations.filter((r) => r.reservationDate === todayIso);
    this.confirmedCount = this.reservations.filter((r) => r.status === 'CONFIRMED').length;
    this.checkedInCount = this.reservations.filter((r) => r.status === 'CHECKED_IN').length;
    this.cancelledCount = this.reservations.filter((r) => r.status === 'CANCELLED').length;

    // Sort helper
    const byStart = (a: Reservation, b: Reservation): number =>
      parseLocalDateTime(a.reservationDate, a.startTime).getTime() -
      parseLocalDateTime(b.reservationDate, b.startTime).getTime();

    this.upcomingReservations = this.reservations
      .filter(
        (r) =>
          r.status === 'CONFIRMED' &&
          parseLocalDateTime(r.reservationDate, r.startTime).getTime() >= now.getTime(),
      )
      .sort(byStart)
      .slice(0, 8);

    this.overdueReservations = this.reservations
      .filter(
        (r) =>
          r.status === 'CONFIRMED' &&
          parseLocalDateTime(r.reservationDate, r.startTime).getTime() < now.getTime(),
      )
      .sort(byStart);

    // Derive live table occupancy from active CHECKED_IN reservations overlapping now
    const activeByTableId = new Map<number, Reservation>();
    for (const res of this.reservations) {
      if (
        res.status === 'CHECKED_IN' &&
        res.diningTable?.tableId &&
        isSlotActiveNow(res.reservationDate, res.startTime, res.endTime, now)
      ) {
        activeByTableId.set(res.diningTable.tableId, res);
      }
    }

    this.tableItems = this.tables.map((table) => {
      const statusUpper = (table.tableStatus || '').toUpperCase();
      if (statusUpper === 'MAINTENANCE') {
        return { table, liveStatus: 'MAINTENANCE', activeReservation: null };
      }
      const activeRes = table.tableId ? activeByTableId.get(table.tableId) ?? null : null;
      return {
        table,
        liveStatus: activeRes ? 'OCCUPIED' : 'AVAILABLE',
        activeReservation: activeRes,
      };
    });

    this.occupiedTablesCount = this.tableItems.filter((item) => item.liveStatus === 'OCCUPIED').length;
    this.availableTablesCount = this.tableItems.filter((item) => item.liveStatus === 'AVAILABLE').length;
    this.maintenanceTablesCount = this.tableItems.filter(
      (item) => item.liveStatus === 'MAINTENANCE',
    ).length;
    this.maintenanceTables = this.tables.filter(
      (t) => (t.tableStatus || '').toUpperCase() === 'MAINTENANCE',
    );

    const operationalTables = this.tables.length - this.maintenanceTablesCount;
    this.occupancyPercent =
      operationalTables > 0 ? Math.round((this.occupiedTablesCount / operationalTables) * 100) : 0;

    // Master data counts
    this.activeCategoriesCount = this.categories.filter((c) => c.active).length;
    this.availableMenuItemsCount = this.menuItems.filter(
      (i) => (i.availabilityStatus || '').toUpperCase() === 'AVAILABLE',
    ).length;
    this.totalCustomers = this.customers.length;

    // Email notification KPI counts
    this.remindersSentCount = this.reservations.filter((r) => !!r.reminderSentAt).length;
    this.remindersSentTodayCount = this.reservations.filter(
      (r) => !!r.reminderSentAt && r.reminderSentAt.startsWith(todayIso),
    ).length;

    const futureConfirmed = this.reservations.filter(
      (r) =>
        r.status === 'CONFIRMED' &&
        parseLocalDateTime(r.reservationDate, r.startTime).getTime() >= now.getTime(),
    );
    this.upcomingUnsentCount = futureConfirmed.filter(
      (r) =>
        !r.reminderSentAt &&
        !!r.customer?.email?.trim() &&
        r.customer.emailNotificationsEnabled !== false,
    ).length;
    this.upcomingUnreachableCount = futureConfirmed.filter(
      (r) => !r.customer?.email?.trim() || r.customer.emailNotificationsEnabled === false,
    ).length;
  }

  get autoReminderLabel(): string {
    if (!this.notificationStatus) {
      return 'Unknown';
    }
    if (!this.notificationStatus.smtpConfigured) {
      return 'SMTP Unset';
    }
    return this.notificationStatus.enabled ? 'Active' : 'Paused';
  }

  get autoReminderMeta(): string {
    if (!this.notificationStatus) {
      return 'Notification status unavailable';
    }
    if (!this.notificationStatus.smtpConfigured) {
      return 'Configure MAIL_HOST env vars';
    }
    return this.notificationStatus.enabled
      ? `Sends ${this.notificationStatus.leadMinutes} min before start`
      : 'Set NOTIFICATIONS_ENABLED=true';
  }
}
