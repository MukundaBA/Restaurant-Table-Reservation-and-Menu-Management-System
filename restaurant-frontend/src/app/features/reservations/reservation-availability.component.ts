import { Component, ChangeDetectorRef, inject } from '@angular/core';
import {
  AbstractControl,
  FormBuilder,
  FormGroup,
  ValidationErrors,
  Validators,
} from '@angular/forms';
import { DiningTable } from '../../core/models/dining-table.model';
import { AvailabilityQuery } from '../../core/models/reservation.model';
import { ReservationService } from '../../core/services/reservation.service';
import { isSlotInPast, toIsoDateString } from '../../core/utils/date-time-helper';
import { parseApiError } from '../../core/utils/error-helper';
import { positiveIntegerValidator } from '../../core/validators/positive-integer.validator';

function dateNotInPastValidator(control: AbstractControl): ValidationErrors | null {
  const date = String(control.value ?? '');
  return date && date < toIsoDateString() ? { pastDate: true } : null;
}

function tomorrowDate(): string {
  const tomorrow = new Date();
  tomorrow.setDate(tomorrow.getDate() + 1);
  return toIsoDateString(tomorrow);
}

@Component({
  selector: 'app-reservation-availability',
  standalone: false,
  templateUrl: './reservation-availability.component.html',
})
export class ReservationAvailabilityComponent {
  private readonly cdr = inject(ChangeDetectorRef);
  readonly minDate = toIsoDateString();
  readonly form: FormGroup;
  tables: DiningTable[] = [];
  searched = false;
  loading = false;
  errorMessage = '';
  private requestId = 0;

  constructor(
    private readonly fb: FormBuilder,
    private readonly reservationService: ReservationService,
  ) {
    this.form = this.fb.group({
      reservationDate: [
        tomorrowDate(),
        [
          Validators.required,
          Validators.pattern(/^\d{4}-\d{2}-\d{2}$/),
          dateNotInPastValidator,
        ],
      ],
      startTime: ['18:00', [Validators.required]],
      endTime: ['20:00', [Validators.required]],
      guestCount: [2, [Validators.required, positiveIntegerValidator]],
    });
  }

  search(): void {
    const requestId = ++this.requestId;
    this.errorMessage = '';
    this.tables = [];
    this.searched = false;
    this.loading = false;
    this.form.markAllAsTouched();
    const raw = this.form.getRawValue();
    if (this.form.invalid || String(raw.startTime) >= String(raw.endTime)) {
      if (String(raw.startTime) >= String(raw.endTime)) {
        this.errorMessage = 'End time must be later than start time.';
      }
      return;
    }
    if (String(raw.reservationDate) < this.minDate ||
      isSlotInPast(String(raw.reservationDate), String(raw.startTime))) {
      this.errorMessage = 'Reservation start time must be in the future.';
      return;
    }

    const query: AvailabilityQuery = {
      reservationDate: String(raw.reservationDate),
      startTime: String(raw.startTime),
      endTime: String(raw.endTime),
      guestCount: Number(raw.guestCount),
    };
    this.loading = true;
    this.searched = true;
    this.reservationService.checkAvailability(query).subscribe({
      next: (tables) => {
        if (requestId !== this.requestId) {
          return;
        }
        this.tables = tables;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (error) => {
        if (requestId !== this.requestId) {
          return;
        }
        this.errorMessage = parseApiError(error).message;
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  clearSearch(): void {
    this.requestId += 1;
    this.loading = false;
    this.searched = false;
    this.tables = [];
    this.errorMessage = '';
  }

  fieldInvalid(name: string): boolean {
    const control = this.form.get(name);
    return !!(control && control.invalid && (control.touched || control.dirty));
  }

  get bookingQuery(): Record<string, string> {
    const raw = this.form.getRawValue();
    return {
      reservationDate: String(raw.reservationDate),
      startTime: String(raw.startTime),
      endTime: String(raw.endTime),
      guestCount: String(raw.guestCount),
    };
  }
}
