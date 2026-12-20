import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { forkJoin } from 'rxjs';
import { MenuCategory } from '../../core/models/menu-category.model';
import { MenuItem } from '../../core/models/menu-item.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-menu-category-detail',
  standalone: false,
  templateUrl: './menu-category-detail.component.html',
})
export class MenuCategoryDetailComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  errorMessage = '';
  category: MenuCategory | null = null;
  items: MenuItem[] = [];

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly categoryService: MenuCategoryService,
    private readonly itemService: MenuItemService,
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
      category: this.categoryService.getById(id),
      allItems: this.itemService.getAll(),
    }).subscribe({
      next: ({ category, allItems }) => {
        this.category = category;
        this.items = allItems.filter((item) => item.category?.categoryId === category.categoryId);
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

  async deleteCategory(): Promise<void> {
    if (!this.category?.categoryId) {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Menu Category',
      message: `Delete "${this.category.categoryName}"? Categories referenced by menu items cannot be deleted.`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }
    this.categoryService.delete(this.category.categoryId).subscribe({
      next: () => {
        this.notification.success(`Category "${this.category?.categoryName}" deleted.`);
        this.router.navigate(['/menu-categories']);
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Delete Blocked');
      },
    });
  }
}
