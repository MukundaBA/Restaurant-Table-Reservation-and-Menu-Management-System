import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-pagination',
  standalone: false,
  template: `
    @if (totalItems > 0) {
      <div class="d-flex flex-wrap align-items-center justify-content-between gap-2 px-3 py-3 border-top">
        <div class="small text-muted">
          Showing <strong>{{ startIndex }}</strong>–<strong>{{ endIndex }}</strong> of
          <strong>{{ totalItems }}</strong>
        </div>

        <div class="d-flex align-items-center gap-3">
          <select
            class="form-select form-select-sm w-auto"
            aria-label="Items per page"
            [ngModel]="pageSize"
            (ngModelChange)="onPageSizeChange($event)"
          >
            @for (size of pageSizeOptions; track size) {
              <option [ngValue]="size">{{ size }} / page</option>
            }
          </select>

          <nav aria-label="Pagination">
            <ul class="pagination pagination-sm mb-0">
              <li class="page-item" [class.disabled]="currentPage <= 1">
                <button type="button" class="page-link" (click)="goToPage(currentPage - 1)">
                  <i class="bi bi-chevron-left"></i>
                </button>
              </li>
              @for (page of visiblePages; track page) {
                <li class="page-item" [class.active]="page === currentPage">
                  <button type="button" class="page-link" (click)="goToPage(page)">{{ page }}</button>
                </li>
              }
              <li class="page-item" [class.disabled]="currentPage >= totalPages">
                <button type="button" class="page-link" (click)="goToPage(currentPage + 1)">
                  <i class="bi bi-chevron-right"></i>
                </button>
              </li>
            </ul>
          </nav>
        </div>
      </div>
    }
  `,
})
export class PaginationComponent {
  @Input() totalItems = 0;
  @Input() pageSize = 10;
  @Input() currentPage = 1;
  @Input() pageSizeOptions = [5, 10, 20, 50];

  @Output() pageChange = new EventEmitter<number>();
  @Output() pageSizeChange = new EventEmitter<number>();

  get totalPages(): number {
    return Math.max(1, Math.ceil(this.totalItems / this.pageSize));
  }

  get startIndex(): number {
    return Math.min(this.totalItems, (this.currentPage - 1) * this.pageSize + 1);
  }

  get endIndex(): number {
    return Math.min(this.totalItems, this.currentPage * this.pageSize);
  }

  get visiblePages(): number[] {
    const total = this.totalPages;
    const start = Math.max(1, this.currentPage - 2);
    const end = Math.min(total, start + 4);
    const pages: number[] = [];
    for (let p = Math.max(1, end - 4); p <= end; p++) {
      pages.push(p);
    }
    return pages;
  }

  goToPage(page: number): void {
    if (page >= 1 && page <= this.totalPages && page !== this.currentPage) {
      this.pageChange.emit(page);
    }
  }

  onPageSizeChange(size: number): void {
    this.pageSizeChange.emit(Number(size));
  }
}
