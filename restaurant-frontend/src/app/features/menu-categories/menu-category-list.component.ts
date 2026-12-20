import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { forkJoin } from 'rxjs';
import { MenuCategory } from '../../core/models/menu-category.model';
import { MenuItem } from '../../core/models/menu-item.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-menu-category-list',
  standalone: false,
  templateUrl: './menu-category-list.component.html',
})
export class MenuCategoryListComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  busyId: number | null = null;
  errorMessage = '';

  categories: MenuCategory[] = [];
  itemCountByCategory = new Map<number, number>();

  searchTerm = '';
  statusFilter: 'ALL' | 'ACTIVE' | 'INACTIVE' = 'ALL';
  currentPage = 1;
  pageSize = 10;

  constructor(
    private readonly categoryService: MenuCategoryService,
    private readonly itemService: MenuItemService,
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
      categories: this.categoryService.getAll(),
      items: this.itemService.getAll(),
    }).subscribe({
      next: ({ categories, items }) => {
        this.categories = [...categories].sort((a, b) =>
          a.categoryName.localeCompare(b.categoryName),
        );
        this.computeItemCounts(items);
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

  get filteredCategories(): MenuCategory[] {
    const q = this.searchTerm.trim().toLowerCase();
    return this.categories.filter((cat) => {
      if (this.statusFilter === 'ACTIVE' && !cat.active) {
        return false;
      }
      if (this.statusFilter === 'INACTIVE' && cat.active) {
        return false;
      }
      if (!q) {
        return true;
      }
      return (
        cat.categoryName.toLowerCase().includes(q) ||
        (cat.description ?? '').toLowerCase().includes(q)
      );
    });
  }

  get pagedCategories(): MenuCategory[] {
    const start = (this.currentPage - 1) * this.pageSize;
    return this.filteredCategories.slice(start, start + this.pageSize);
  }

  getItemCount(categoryId?: number): number {
    if (!categoryId) {
      return 0;
    }
    return this.itemCountByCategory.get(categoryId) ?? 0;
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

  toggleActive(category: MenuCategory): void {
    if (!category.categoryId) {
      return;
    }
    this.busyId = category.categoryId;
    this.categoryService
      .update(category.categoryId, { ...category, active: !category.active })
      .subscribe({
        next: (updated) => {
          this.notification.success(
            `Category "${updated.categoryName}" marked as ${updated.active ? 'Active' : 'Inactive'}.`,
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

  async deleteCategory(category: MenuCategory): Promise<void> {
    if (!category.categoryId) {
      return;
    }
    const count = this.getItemCount(category.categoryId);
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Menu Category',
      message:
        count > 0
          ? `"${category.categoryName}" currently has ${count} menu item(s). The backend prevents deleting referenced categories. Continue anyway?`
          : `Are you sure you want to delete "${category.categoryName}"? This action cannot be undone.`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });

    if (!confirmed) {
      return;
    }

    this.busyId = category.categoryId;
    this.categoryService.delete(category.categoryId).subscribe({
      next: () => {
        this.notification.success(`Category "${category.categoryName}" deleted.`);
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

  private computeItemCounts(items: MenuItem[]): void {
    const map = new Map<number, number>();
    for (const item of items) {
      const id = item.category?.categoryId;
      if (id) {
        map.set(id, (map.get(id) ?? 0) + 1);
      }
    }
    this.itemCountByCategory = map;
  }
}
