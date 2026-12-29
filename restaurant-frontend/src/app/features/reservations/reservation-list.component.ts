import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import {
  NotificationStatus,
  Reservation,
  ReservationStatus,
} from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { parseApiError } from '../../core/utils/error-helper';

type ReservationStatusFilter = 'ALL' | ReservationStatus;

@Component({
  selector: 'app-reservation-list',
  standalone: false,
  templateUrl: './reservation-list.component.html',
})
export class ReservationListComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  busyId: number | null = null;
  errorMessage = '';
  reservations: Reservation[] = [];
  notificationStatus: NotificationStatus | null = null;
  searchTerm = '';
  statusFilter: ReservationStatusFilter = 'ALL';
  dateFilter = '';
  currentPage = 1;
  pageSize = 10;

  constructor(
    private readonly reservationService: ReservationService,
    private readonly confirmDialog: ConfirmDialogService,
    private readonly notification: NotificationService,
  ) {}

  ngOnInit(): void {
    this.loadReservations();
    this.loadNotificationStatus();
  }

  loadNotificationStatus(): void {
    this.reservationService.getNotificationStatus().subscribe({
      next: (status) => {
        this.notificationStatus = status;
        this.cdr.markForCheck();
      },
      error: () => {
        this.notificationStatus = null;
        this.cdr.markForCheck();
      },
    });
  }

  loadReservations(): void {
    this.loading = true;
    this.errorMessage = '';
    this.reservationService.getAll().subscribe({
      next: (reservations) => {
        this.reservations = [...reservations].sort((a, b) =>
          `${b.reservationDate}T${b.startTime}`.localeCompare(
            `${a.reservationDate}T${a.startTime}`,
          ),
        );
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        this.errorMessage = parseApiError(error).message;
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  get filteredReservations(): Reservation[] {
    const query = this.searchTerm.trim().toLowerCase();
    return this.reservations.filter((reservation) => {
      const customer = reservation.customer;
      const table = reservation.diningTable;
      const matchesSearch =
        !query ||
        (reservation.reservationCode ?? '').toLowerCase().includes(query) ||
        (customer.customerName ?? '').toLowerCase().includes(query) ||
        (customer.phone ?? '').toLowerCase().includes(query) ||
        String(table.tableNumber ?? table.tableId ?? '').includes(query);
      return (
        matchesSearch &&
        (this.statusFilter === 'ALL' || reservation.status === this.statusFilter) &&
        (!this.dateFilter || reservation.reservationDate === this.dateFilter)
      );
    });
  }

  get pagedReservations(): Reservation[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredReservations.slice(start, start + this.pageSize);
  }

  onFilterChange(): void {
    this.currentPage = 1;
  }

  onPageSizeChange(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
  }

  async cancelReservation(reservation: Reservation): Promise<void> {
    const id = reservation.reservationId;
    if (!id || reservation.status !== 'CONFIRMED') {
      return;
    }

    const confirmed = await this.confirmDialog.confirm({
      title: 'Cancel Reservation',
      message: `Cancel reservation ${reservation.reservationCode || `#${id}`}? The record will remain in the system and its table slot will be released.`,
      confirmLabel: 'Cancel reservation',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = id;
    this.reservationService.cancel(id).subscribe({
      next: () => {
        this.notification.success('Reservation cancelled.');
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadReservations();
      },
      error: (error) => {
        this.notification.error(parseApiError(error).message, 'Unable to Cancel');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }

  async checkInReservation(reservation: Reservation): Promise<void> {
    const id = reservation.reservationId;
    if (!id || reservation.status !== 'CONFIRMED') {
      return;
    }

    const confirmed = await this.confirmDialog.confirm({
      title: 'Check In Guest',
      message: `Mark ${reservation.customer.customerName || 'this guest'} as checked in?`,
      confirmLabel: 'Check in',
      variant: 'primary',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = id;
    this.reservationService.checkIn(id).subscribe({
      next: () => {
        this.notification.success('Guest checked in.');
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadReservations();
      },
      error: (error) => {
        this.notification.error(parseApiError(error).message, 'Unable to Check In');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }

  async sendReminderEmail(reservation: Reservation): Promise<void> {
    const id = reservation.reservationId;
    if (!id || reservation.status !== 'CONFIRMED') {
      return;
    }
    const email = reservation.customer.email?.trim();
    if (!email) {
      this.notification.warning(
        'Add an email address to this customer profile before sending a reminder.',
        'Email Missing',
      );
      return;
    }
    if (reservation.customer.emailNotificationsEnabled === false) {
      this.notification.warning(
        'This customer has opted out of email notifications.',
        'Opted Out',
      );
      return;
    }

    const confirmed = await this.confirmDialog.confirm({
      title: 'Send Reminder Email',
      message: `Send an upcoming reservation reminder for ${reservation.reservationCode || `#${id}`} to ${email}?`,
      confirmLabel: 'Send email',
      variant: 'primary',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = id;
    this.reservationService.sendReminder(id).subscribe({
      next: () => {
        this.notification.success(`Reminder email sent to ${email}.`);
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadReservations();
      },
      error: (error) => {
        this.notification.error(parseApiError(error).message, 'Unable to Send Reminder');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }
}
