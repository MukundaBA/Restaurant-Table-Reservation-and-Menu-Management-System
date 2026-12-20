import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { DiningTable } from '../../core/models/dining-table.model';
import { Reservation } from '../../core/models/reservation.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { DiningTableService } from '../../core/services/dining-table.service';
import { NotificationService } from '../../core/services/notification.service';
import { ReservationService } from '../../core/services/reservation.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-dining-table-list',
  standalone: false,
  templateUrl: './dining-table-list.component.html',
})
export class DiningTableListComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  busyId: number | null = null;
  errorMessage = '';

  tables: DiningTable[] = [];
  reservationCountByTable = new Map<number, number>();
  sections: string[] = [];

  viewMode: 'grid' | 'table' = 'table';
  searchTerm = '';
  sectionFilter = 'ALL';
  statusFilter: 'ALL' | 'AVAILABLE' | 'MAINTENANCE' = 'ALL';
  currentPage = 1;
  pageSize = 10;

  constructor(
    private readonly tableService: DiningTableService,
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
      tables: this.tableService.getAll(),
      reservations: this.reservationService.getAll(),
    }).subscribe({
      next: ({ tables, reservations }) => {
        this.tables = [...tables].sort((a, b) => a.tableNumber - b.tableNumber);
        this.sections = Array.from(new Set(this.tables.map((t) => t.sectionName))).sort((a, b) =>
          a.localeCompare(b),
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

  get filteredTables(): DiningTable[] {
    const q = this.searchTerm.trim().toLowerCase();
    return this.tables.filter((table) => {
      if (this.sectionFilter !== 'ALL' && table.sectionName !== this.sectionFilter) {
        return false;
      }
      if (
        this.statusFilter !== 'ALL' &&
        (table.tableStatus || '').toUpperCase() !== this.statusFilter
      ) {
        return false;
      }
      if (!q) {
        return true;
      }
      return (
        String(table.tableNumber).includes(q) ||
        table.sectionName.toLowerCase().includes(q) ||
        `table ${table.tableNumber}`.includes(q)
      );
    });
  }

  get pagedTables(): DiningTable[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredTables.slice(start, start + this.pageSize);
  }

  get totalSeats(): number {
    return this.filteredTables.reduce((sum, t) => sum + t.seatingCapacity, 0);
  }

  getReservationCount(tableId?: number): number {
    return tableId ? this.reservationCountByTable.get(tableId) ?? 0 : 0;
  }

  onSearchChange(term: string): void {
    this.searchTerm = term;
    this.currentPage = 1;
  }

  onFilterChange(): void {
    this.currentPage = 1;
  }

  onPageSizeChange(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
  }

  toggleStatus(table: DiningTable): void {
    if (!table.tableId) {
      return;
    }
    const nextStatus =
      (table.tableStatus || '').toUpperCase() === 'AVAILABLE' ? 'MAINTENANCE' : 'AVAILABLE';

    this.busyId = table.tableId;
    this.tableService.update(table.tableId, { ...table, tableStatus: nextStatus }).subscribe({
      next: (updated) => {
        this.notification.success(
          `Table ${updated.tableNumber} marked as ${updated.tableStatus}.`,
        );
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadData();
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Update Failed');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }

  async deleteTable(table: DiningTable): Promise<void> {
    if (!table.tableId) {
      return;
    }
    const count = this.getReservationCount(table.tableId);
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Dining Table',
      message:
        count > 0
          ? `Table ${table.tableNumber} is referenced by ${count} reservation(s). The backend blocks deletion of referenced tables. Continue anyway?`
          : `Are you sure you want to delete Table ${table.tableNumber} (${table.sectionName})?`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = table.tableId;
    this.tableService.delete(table.tableId).subscribe({
      next: () => {
        this.notification.success(`Table ${table.tableNumber} deleted.`);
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
      const id = res.diningTable?.tableId;
      if (id) {
        map.set(id, (map.get(id) ?? 0) + 1);
      }
    }
    this.reservationCountByTable = map;
  }
}
