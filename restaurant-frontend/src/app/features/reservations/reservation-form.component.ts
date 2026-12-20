import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { Customer } from '../../core/models/customer.model';
import { DiningTable } from '../../core/models/dining-table.model';
import { Reservation } from '../../core/models/reservation.model';
import { CustomerService } from '../../core/services/customer.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { isSlotInPast, toIsoDateString } from '../../core/utils/date-time-helper';
import { parseApiError } from '../../core/utils/error-helper';
import { positiveIntegerValidator } from '../../core/validators/positive-integer.validator';

function bookingWindowValidator(control: AbstractControl): ValidationErrors | null {
  const { reservationDate, startTime, endTime } = control.value ?? {};
  const errors: ValidationErrors = {};
  if (reservationDate && startTime && isSlotInPast(reservationDate, startTime)) {
    errors['pastStart'] = true;
  }
  if (startTime && endTime && startTime >= endTime) {
    errors['invalidWindow'] = true;
  }
  return Object.keys(errors).length ? errors : null;
}

function tomorrowDate(): string {
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  return toIsoDateString(tomorrow);
}

@Component({
  selector: 'app-reservation-form',
  standalone: false,
  templateUrl: './reservation-form.component.html',
})
export class ReservationFormComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  readonly minDate = toIsoDateString();
  readonly form: FormGroup;
  readonly isEditMode: boolean;
  reservationId: number | null = null;
  existingReservation: Reservation | null = null;
  customers: Customer[] = [];
  availableTables: Array<Partial<DiningTable> & { tableId: number }> = [];
  availabilitySearched = false;
  loading = false;
  availabilityLoading = false;
  submitting = false;
  errorMessage = '';
  serverErrors: Record<string, string> = {};

  private readonly requestedTableId: number | null;
  private availabilityRequestId = 0;

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly customerService: CustomerService,
    private readonly reservationService: ReservationService,
    private readonly notification: NotificationService,
  ) {
    const idParam = this.route.snapshot.paramMap.get('id');
    this.reservationId = idParam ? Number(idParam) : null;
    this.isEditMode = this.reservationId !== null;
    const query = this.route.snapshot.queryParamMap;
    this.requestedTableId = Number(query.get('tableId')) || null;
    this.form = this.fb.group(
      {
        customerId: [Number(query.get('customerId')) || '', [Validators.required]],
        reservationDate: [
          query.get('reservationDate') || tomorrowDate(),
          [Validators.required, Validators.pattern(/^\d{4}-\d{2}-\d{2}$/)],
        ],
        startTime: [query.get('startTime') || '18:00', [Validators.required]],
        endTime: [query.get('endTime') || '20:00', [Validators.required]],
        guestCount: [
          Number(query.get('guestCount')) || 2,
          [Validators.required, positiveIntegerValidator],
        ],
        tableId: ['', [Validators.required]],
        specialRequest: ['', [Validators.maxLength(500)]],
      },
      { validators: bookingWindowValidator },
    );
  }

  ngOnInit(): void {
    this.loading = true;
    const reservation$ = this.reservationId
      ? this.reservationService.getById(this.reservationId)
      : of(null);
    forkJoin({
      customers: this.customerService.getAll(),
      reservation: reservation$,
    }).subscribe({
      next: ({ customers, reservation }) => {
        this.customers = [...customers].sort((a, b) =>
          a.customerName.localeCompare(b.customerName),
        );
        if (reservation) {
          this.existingReservation = reservation;
          this.form.patchValue({
            customerId: reservation.customer.customerId,
            reservationDate: reservation.reservationDate,
            startTime: reservation.startTime.slice(0, 5),
            endTime: reservation.endTime.slice(0, 5),
            guestCount: reservation.guestCount,
            tableId: reservation.diningTable.tableId,
            specialRequest: reservation.specialRequest ?? '',
          });
        }
        this.loading = false;
        this.cdr.markForCheck();
        if (
          (reservation && reservation.status !== 'CANCELLED') ||
          (!reservation && this.requestedTableId)
        ) {
          this.checkAvailability();
        }
      },
      error: (error) => {
        this.errorMessage = parseApiError(error).message;
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  checkAvailability(): void {
    const requestId = ++this.availabilityRequestId;
    this.errorMessage = '';
    this.serverErrors = {};
    const dateControl = this.form.get('reservationDate');
    const startControl = this.form.get('startTime');
    const endControl = this.form.get('endTime');
    const guestsControl = this.form.get('guestCount');
    if (!dateControl || !startControl || !endControl || !guestsControl) {
      return;
    }
    dateControl.markAsTouched();
    startControl.markAsTouched();
    endControl.markAsTouched();
    guestsControl.markAsTouched();

    const windowErrors = this.form.errors ?? {};
    const invalid =
      dateControl.invalid ||
      startControl.invalid ||
      endControl.invalid ||
      guestsControl.invalid ||
      !!windowErrors['pastStart'] ||
      !!windowErrors['invalidWindow'];
    if (invalid) {
      return;
    }

    this.availabilityLoading = true;
    this.availableTables = [];
    this.availabilitySearched = false;
    this.form.get('tableId')?.setValue('');
    this.reservationService
      .checkAvailability({
        reservationDate: dateControl.value,
        startTime: startControl.value,
        endTime: endControl.value,
        guestCount: Number(guestsControl.value),
      })
      .subscribe({
        next: (tables) => {
          if (requestId !== this.availabilityRequestId) {
            return;
          }
          const currentTable = this.existingReservation?.diningTable;
          const options: Array<Partial<DiningTable> & { tableId: number }> = [...tables].filter(
            (table): table is DiningTable & { tableId: number } =>
              table.tableId !== undefined,
          );
          if (
            currentTable?.tableId &&
            currentTable.tableStatus?.toUpperCase() === 'AVAILABLE' &&
            !options.some((table) => table.tableId === currentTable.tableId)
          ) {
            options.push(currentTable);
          }
          this.availableTables = options.sort(
            (a, b) => (a.tableNumber ?? 0) - (b.tableNumber ?? 0),
          );
          this.availabilitySearched = true;
          const preferredId =
            this.existingReservation?.diningTable.tableId ?? this.requestedTableId;
          if (preferredId && options.some((table) => table.tableId === preferredId)) {
            this.form.get('tableId')?.setValue(preferredId);
          }
          this.availabilityLoading = false;
          this.cdr.markForCheck();
        },
        error: (error) => {
          if (requestId !== this.availabilityRequestId) {
            return;
          }
          this.errorMessage = parseApiError(error).message;
          this.availabilityLoading = false;
          this.cdr.markForCheck();
        },
      });
  }

  clearAvailability(): void {
    this.availabilityRequestId += 1;
    this.availabilityLoading = false;
    this.errorMessage = '';
    this.availableTables = [];
    this.availabilitySearched = false;
    this.form.get('tableId')?.setValue('');
  }

  fieldInvalid(name: string): boolean {
    const control = this.form.get(name);
    const serverField =
      name === 'customerId' ? 'customer.customerId' : name === 'tableId' ? 'diningTable.tableId' : name;
    return (
      !!(control && control.invalid && (control.touched || control.dirty)) ||
      !!this.serverErrors[serverField]
    );
  }

  onSubmit(): void {
    this.errorMessage = '';
    this.serverErrors = {};
    if (this.existingReservation?.status === 'CANCELLED') {
      this.errorMessage = 'Cancelled reservations cannot be edited.';
      return;
    }
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    const raw = this.form.getRawValue();
    const tableId = Number(raw.tableId);
    if (!this.availableTables.some((table) => table.tableId === tableId)) {
      this.errorMessage = 'Check table availability before saving this reservation.';
      return;
    }

    const payload: Reservation = {
      ...(this.reservationId ? { reservationId: this.reservationId } : {}),
      customer: { customerId: Number(raw.customerId) },
      diningTable: { tableId },
      reservationDate: String(raw.reservationDate),
      startTime: String(raw.startTime),
      endTime: String(raw.endTime),
      guestCount: Number(raw.guestCount),
      specialRequest: String(raw.specialRequest ?? '').trim() || null,
    };
    this.submitting = true;
    const request$ =
      this.reservationId === null
        ? this.reservationService.create(payload)
        : this.reservationService.update(this.reservationId, payload);

    request$.subscribe({
      next: (saved) => {
        this.notification.success(
          this.isEditMode ? 'Reservation updated.' : 'Reservation created and confirmed.',
        );
        this.submitting = false;
        this.cdr.markForCheck();
        this.router.navigate(['/reservations', saved.reservationId]);
      },
      error: (error) => {
        const parsed = parseApiError(error);
        this.errorMessage = parsed.message;
        this.serverErrors = parsed.validationErrors;
        this.submitting = false;
        this.cdr.markForCheck();
      },
    });
  }
}
