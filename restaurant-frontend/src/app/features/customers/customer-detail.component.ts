import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { Customer } from '../../core/models/customer.model';
import { Reservation } from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { CustomerService } from '../../core/services/customer.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-customer-detail',
  standalone: false,
  templateUrl: './customer-detail.component.html',
})
export class CustomerDetailComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  errorMessage = '';
  customer: Customer | null = null;
  reservations: Reservation[] = [];

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly customerService: CustomerService,
    private readonly reservationService: ReservationService,
    private readonly confirmDialog: ConfirmDialogService,
    private readonly notification: NotificationService,
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (id) {
      this.loadDetail(id);
    }
  }

  loadDetail(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    forkJoin({
      customer: this.customerService.getById(id),
      allReservations: this.reservationService.getAll(),
    }).subscribe({
      next: ({ customer, allReservations }) => {
        this.customer = customer;
        this.reservations = allReservations
          .filter((r) => r.customer?.customerId === customer.customerId)
          .sort((a, b) => b.reservationDate.localeCompare(a.reservationDate));
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = parseApiError(err).message;
        this.loading = false;
        this.cdr.markForCheck();
      },
    });
  }

  async deleteCustomer(): Promise<void> {
    if (!this.customer?.customerId) {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Customer',
      message: `Delete "${this.customer.customerName}"? Customers referenced by reservations (including cancelled ones) cannot be deleted.`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }
    this.customerService.delete(this.customer.customerId).subscribe({
      next: () => {
        this.notification.success(`Customer "${this.customer?.customerName}" deleted.`);
        this.router.navigate(['/customers']);
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Delete Blocked');
      },
    });
  }
}
