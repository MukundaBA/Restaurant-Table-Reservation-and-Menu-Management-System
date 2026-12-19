import { Component } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { DiningTable } from '../../core/models/dining-table.model';
import { AvailabilityQuery } from '../../core/models/reservation.model';
import { ReservationService } from '../../core/services/reservation.service';
import { isSlotInPast, toIsoDateString } from '../../core/utils/date-time-helper';
import { parseApiError } from '../../core/utils/error-helper';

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
  readonly minDate = toIsoDateString();
  readonly form: FormGroup;
  tables: DiningTable[] = [];
  searched = false;
  loading = false;
  errorMessage = '';

  constructor(
    private readonly fb: FormBuilder,
    private readonly reservationService: ReservationService,
  ) {
    this.form = this.fb.group({
      reservationDate: [tomorrowDate(), [Validators.required]],
      startTime: ['18:00', [Validators.required]],
      endTime: ['20:00', [Validators.required]],
      guestCount: [
        2,
        [
          Validators.required,
          Validators.min(1),
          Validators.pattern(/^[1-9]\d*$/),
        ],
      ],
    });
  }

  search(): void {
    this.errorMessage = '';
    this.tables = [];
    this.searched = false;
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
    this.tables = [];
    this.reservationService.checkAvailability(query).subscribe({
      next: (tables) => {
        this.tables = tables;
        this.loading = false;
      },
      error: (error) => {
        this.errorMessage = parseApiError(error).message;
        this.loading = false;
      },
    });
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
