import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { MenuItem } from '../../core/models/menu-item.model';
import { ConfirmDialogService } from '../../core/services/confirm-dialog.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-menu-item-detail',
  standalone: false,
  templateUrl: './menu-item-detail.component.html',
})
export class MenuItemDetailComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  loading = false;
  errorMessage = '';
  item: MenuItem | null = null;

  constructor(
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly itemService: MenuItemService,
    private readonly confirmDialog: ConfirmDialogService,
    private readonly notification: NotificationService,
  ) {}

  ngOnInit(): void {
    const id = Number(this.route.snapshot.paramMap.get('id'));
    if (id) {
      this.loadItem(id);
    }
  }

  loadItem(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.itemService.getById(id).subscribe({
      next: (item) => {
        this.item = item;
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

  async deleteItem(): Promise<void> {
    if (!this.item?.itemId) {
      return;
    }
    const confirmed = await this.confirmDialog.confirm({
      title: 'Delete Menu Item',
      message: `Are you sure you want to delete "${this.item.itemName}"?`,
      confirmLabel: 'Delete',
      variant: 'danger',
    });
    if (!confirmed) {
      return;
    }
    this.itemService.delete(this.item.itemId).subscribe({
      next: () => {
        this.notification.success(`"${this.item?.itemName}" deleted.`);
        this.router.navigate(['/menu-items']);
      },
      error: (err) => {
        this.notification.error(parseApiError(err).message, 'Delete Failed');
      },
    });
  }
}
