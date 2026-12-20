import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { MenuCategory } from '../../core/models/menu-category.model';
import { MenuItem } from '../../core/models/menu-item.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';
import { resolveMenuItemPhoto } from '../../core/utils/menu-item-image';

@Component({
  selector: 'app-menu-item-list',
  standalone: false,
  templateUrl: './menu-item-list.component.html',
})
export class MenuItemListComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  busyId: number | null = null;
  errorMessage = '';

  items: MenuItem[] = [];
  categories: MenuCategory[] = [];

  searchTerm = '';
  categoryFilter = 'ALL';
  statusFilter: 'ALL' | 'AVAILABLE' | 'UNAVAILABLE' = 'ALL';
  sortBy: 'name' | 'price-asc' | 'price-desc' = 'name';
  currentPage = 1;
  pageSize = 10;

  constructor(
    private readonly itemService: MenuItemService,
    private readonly categoryService: MenuCategoryService,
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
      items: this.itemService.getAll(),
      categories: this.categoryService.getAll(),
    }).subscribe({
      next: ({ items, categories }) => {
        this.items = items;
        this.categories = [...categories].sort((a, b) =>
          a.categoryName.localeCompare(b.categoryName),
        );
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

  get filteredItems(): MenuItem[] {
    const q = this.searchTerm.trim().toLowerCase();
    const list = this.items.filter((item) => {
      if (this.categoryFilter !== 'ALL' && String(item.category?.categoryId) !== this.categoryFilter) {
        return false;
      }
      if (
        this.statusFilter !== 'ALL' &&
        (item.availabilityStatus || '').toUpperCase() !== this.statusFilter
      ) {
        return false;
      }
      if (!q) {
        return true;
      }
      return (
        item.itemName.toLowerCase().includes(q) ||
        (item.description ?? '').toLowerCase().includes(q) ||
        (item.dietaryLabel ?? '').toLowerCase().includes(q) ||
        (item.category?.categoryName ?? '').toLowerCase().includes(q)
      );
    });

    if (this.sortBy === 'price-asc') {
      return [...list].sort((a, b) => Number(a.price) - Number(b.price));
    }
    if (this.sortBy === 'price-desc') {
      return [...list].sort((a, b) => Number(b.price) - Number(a.price));
    }
    return [...list].sort((a, b) => a.itemName.localeCompare(b.itemName));
  }

  get pagedItems(): MenuItem[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredItems.slice(start, start + this.pageSize);
  }

  getItemImage(item: MenuItem): string {
    return resolveMenuItemPhoto(item)?.src ?? '';
  }

  getItemImagePlaceholderIcon(item: MenuItem): string {
    return item.category?.categoryName?.trim().toLowerCase() === 'drinks'
      ? 'bi-cup-straw'
      : 'bi-egg-fried';
  }

  getItemImageAlt(item: MenuItem): string {
    return resolveMenuItemPhoto(item)?.alt ?? '';
  }

  onFilterChange(): void {
    this.currentPage = 1;
  }

  onSearchChange(term: string): void {
    this.searchTerm = term;
    this.currentPage = 1;
  }

  onPageSizeChange(size: number): void {
    this.pageSize = size;
    this.currentPage = 1;
  }

  toggleAvailability(item: MenuItem): void {
    if (!item.itemId) {
      return;
    }
    const nextStatus =
      (item.availabilityStatus || '').toUpperCase() === 'AVAILABLE' ? 'UNAVAILABLE' : 'AVAILABLE';

    this.busyId = item.itemId;
    this.itemService.update(item.itemId, { ...item, availabilityStatus: nextStatus }).subscribe({
      next: (updated) => {
        this.notification.success(`"${updated.itemName}" marked as ${updated.availabilityStatus}.`);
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

  async deleteItem(item: MenuItem): Promise<void> {
    if (!item.itemId) {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Menu Item',
      message: `Are you sure you want to delete "${item.itemName}"? This action cannot be undone.`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }

    this.busyId = item.itemId;
    this.itemService.delete(item.itemId).subscribe({
      next: () => {
        this.notification.success(`"${item.itemName}" deleted.`);
        this.busyId = null;
        this.cdr.markForCheck();
        this.loadData();
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Delete Failed');
        this.busyId = null;
        this.cdr.markForCheck();
      },
    });
  }
}
