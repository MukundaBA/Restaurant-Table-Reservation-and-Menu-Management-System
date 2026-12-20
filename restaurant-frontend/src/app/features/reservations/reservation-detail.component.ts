import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { Reservation } from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-reservation-detail',
  standalone: false,
  templateUrl: './reservation-detail.component.html',
})
export class ReservationDetailComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  reservation: Reservation | null = null;
  loading = false;
  busy = false;
  errorMessage = '';

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly reservationService: ReservationService,
    private readonly confirmDialog: ConfirmDialogService,
    private readonly notification: NotificationService,
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (!Number.isInteger(id) || id <= 0) {
      this.errorMessage = 'Invalid reservation ID.';
      return;
    }
    this.loadReservation(id);
  }

  loadReservation(id = Number(this.route.snapshot.paramMap.get('id'))): void {
    this.loading = true;
    this.errorMessage = '';
    this.reservationService.getById(id).subscribe({
      next: (reservation) => {
        this.reservation = reservation;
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

  async cancelReservation(): Promise<void> {
    const reservation = this.reservation;
    if (!reservation?.reservationId || reservation.status !== 'CONFIRMED') {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Cancel Reservation',
      message: `Cancel reservation ${reservation.reservationCode || `#${reservation.reservationId}`}? Its table slot will be released.`,
      confirmLabel: 'Cancel reservation',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }
    this.busy = true;
    this.reservationService.cancel(reservation.reservationId).subscribe({
      next: (updated) => {
        this.reservation = updated;
        this.busy = false;
        this.cdr.markForCheck();
        this.notification.success('Reservation cancelled.');
      },
      error: (error) => {
        this.busy = false;
        this.cdr.markForCheck();
        this.notification.error(parseApiError(error).message, 'Unable to Cancel');
      },
    });
  }

  async checkInReservation(): Promise<void> {
    const reservation = this.reservation;
    if (!reservation?.reservationId || reservation.status !== 'CONFIRMED') {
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
    this.busy = true;
    this.reservationService.checkIn(reservation.reservationId).subscribe({
      next: (updated) => {
        this.reservation = updated;
        this.busy = false;
        this.cdr.markForCheck();
        this.notification.success('Guest checked in.');
      },
      error: (error) => {
        this.busy = false;
        this.cdr.markForCheck();
        this.notification.error(parseApiError(error).message, 'Unable to Check In');
      },
    });
  }

  editReservation(): void {
    if (this.reservation?.reservationId) {
      this.router.navigate(['/reservations', this.reservation.reservationId, 'edit']);
    }
  }
}
