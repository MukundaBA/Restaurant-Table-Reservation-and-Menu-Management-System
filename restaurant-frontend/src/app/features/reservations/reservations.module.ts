import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared.module';
import { ReservationAvailabilityComponent } from './reservation-availability.component';
import { ReservationDetailComponent } from './reservation-detail.component';
import { ReservationFormComponent } from './reservation-form.component';
import { ReservationListComponent } from './reservation-list.component';

@NgModule({
  declarations: [
    ReservationAvailabilityComponent,
    ReservationDetailComponent,
    ReservationFormComponent,
    ReservationListComponent,
  ],
  imports: [SharedModule],
  exports: [
    ReservationAvailabilityComponent,
    ReservationDetailComponent,
    ReservationFormComponent,
    ReservationListComponent,
  ],
})
export class ReservationsModule {}
