import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { Customer } from '../../core/models/customer.model';
import { Reservation } from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { CustomerService } from '../../core/services/customer.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-customer-list',
  standalone: false,
  templateUrl: './customer-list.component.html',
})
export class CustomerListComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  busyId: number | null = null;
  errorMessage = '';

  customers: Customer[] = [];
  bookingCountByCustomer = new Map<number, number>();

  searchTerm = '';
  currentPage = 1;
  pageSize = 10;

  constructor(
    private readonly customerService: CustomerService,
    private readonly reservationService: ReservationService,
    private readonly notification: NotificationService,
    private readonly confirmDialog: ConfirmDialogService,
  ) {}

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = '';
    forkJoin({
      customers: this.customerService.getAll(),
      reservations: this.reservationService.getAll(),
    }).subscribe({
      next: ({ customers, reservations }) => {
        this.customers = [...customers].sort((a, b) =>
          a.customerName.localeCompare(b.customerName),
        );
        this.computeCounts(reservations);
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

  get filteredCustomers(): Customer[] {
    const q = this.searchTerm.trim().toLowerCase();
    if (!q) {
      return this.customers;
    }
    return this.customers.filter(
      (c) =>
        c.customerName.toLowerCase().includes(q) ||
        c.phone.toLowerCase().includes(q) ||
        (c.email ?? '').toLowerCase().includes(q) ||
        (c.notes ?? '').toLowerCase().includes(q),
    );
  }

  get pagedCustomers(): Customer[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredCustomers.slice(start, start + this.pageSize);
  }

  getBookingCount(customerId?: number): number {
    return customerId ? this.bookingCountByCustomer.get(customerId) ?? 0 : 0;
  }

  onSearchChange(term: string): void {
    this.searchTerm = term;
    this.currentPage = 1;
  }

  onPageSizeChange(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
  }

  async deleteCustomer(customer: Customer): Promise<void> {
    if (!customer.customerId) {
      return;
    }
    const count = this.getBookingCount(customer.customerId);
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Customer',
      message:
        count > 0
          ? `"${customer.customerName}" has ${count} reservation(s). The backend protects customers with reservation history from deletion. Continue anyway?`
          : `Are you sure you want to delete "${customer.customerName}"?`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = customer.customerId;
    this.customerService.delete(customer.customerId).subscribe({
      next: () => {
        this.notification.success(`Customer "${customer.customerName}" deleted.`);
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadData();
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Delete Blocked');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }

  private computeCounts(reservations: Reservation[]): void {
    const map = new Map<number, number>();
    for (const res of reservations) {
      const id = res.customer?.customerId;
      if (id) {
        map.set(id, (map.get(id) ?? 0) + 1);
      }
    }
    this.bookingCountByCustomer = map;
  }
}
