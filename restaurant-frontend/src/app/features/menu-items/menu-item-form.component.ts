import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MenuCategory } from '../../core/models/menu-category.model';
import { MenuItemAvailability } from '../../core/models/menu-item.model';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { MenuItemService } from '../../core/services/menu-item.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-menu-item-form',
  standalone: false,
  templateUrl: './menu-item-form.component.html',
})
export class MenuItemFormComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  form: FormGroup;
  categories: MenuCategory[] = [];
  itemId: number | null = null;
  isEditMode = false;
  loading = false;
  submitting = false;
  errorMessage = '';
  serverErrors: Record<string, string> = {};

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly itemService: MenuItemService,
    private readonly categoryService: MenuCategoryService,
    private readonly notification: NotificationService,
  ) {
    this.form = this.fb.group({
      itemName: ['', [Validators.required, Validators.maxLength(150), Validators.pattern(/\S+/)]],
      description: ['', [Validators.maxLength(500)]],
      categoryId: ['', [Validators.required]],
      price: [
        '',
        [
          Validators.required,
          Validators.min(0.01),
          Validators.max(99999999.99),
          Validators.pattern(/^\d{1,8}(\.\d{1,2})?$/),
        ],
      ],
      dietaryLabel: ['', [Validators.maxLength(50)]],
      availabilityStatus: ['AVAILABLE', [Validators.required]],
    });
  }

  ngOnInit(): void {
    this.loadCategories();
    const idParam = this.route.snapshot.paramMap.get('id');
    const preselectedCategory = this.route.snapshot.queryParamMap.get('categoryId');

    if (idParam) {
      this.itemId = Number(idParam);
      this.isEditMode = true;
      this.loadItem(this.itemId);
    } else if (preselectedCategory) {
      this.form.patchValue({ categoryId: Number(preselectedCategory) });
    }
  }

  loadCategories(): void {
    this.categoryService.getAll().subscribe({
      next: (categories) => {
        this.categories = [...categories].sort((a, b) =>
          a.categoryName.localeCompare(b.categoryName),
        );
        this.cdr.markForCheck();
      },
      error: (err) => {
        this.errorMessage = parseApiError(err).message;
        this.cdr.markForCheck();
      },
    });
  }

  loadItem(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.itemService.getById(id).subscribe({
      next: (item) => {
        this.form.patchValue({
          itemName: item.itemName,
          description: item.description ?? '',
          categoryId: item.category?.categoryId ?? '',
          price: item.price,
          dietaryLabel: item.dietaryLabel ?? '',
          availabilityStatus: (item.availabilityStatus || 'AVAILABLE').toUpperCase(),
        });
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

  onSubmit(): void {
    this.errorMessage = '';
    this.serverErrors = {};

    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }

    const raw = this.form.getRawValue();
    const payload = {
      itemName: String(raw.itemName).trim(),
      description: String(raw.description ?? '').trim() || null,
      category: { categoryId: Number(raw.categoryId) },
      price: Number(raw.price),
      dietaryLabel: String(raw.dietaryLabel ?? '').trim() || null,
      availabilityStatus: raw.availabilityStatus as MenuItemAvailability,
    };

    this.submitting = true;
    const request$ =
      this.isEditMode && this.itemId
        ? this.itemService.update(this.itemId, { itemId: this.itemId, ...payload })
        : this.itemService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.notification.success(
          this.isEditMode
            ? `Menu item "${saved.itemName}" updated.`
            : `Menu item "${saved.itemName}" created.`,
        );
        this.submitting = false;
        this.cdr.markForCheck();
        this.router.navigate(['/menu-items']);
      },
      error: (err) => {
        const parsed = parseApiError(err);
        this.errorMessage = parsed.message;
        this.serverErrors = parsed.validationErrors;
        this.submitting = false;
        this.cdr.markForCheck();
      },
    });
  }

  fieldInvalid(name: string): boolean {
    const control = this.form.get(name);
    const serverKey = name === 'categoryId' ? 'category.categoryId' : name;
    return (
      !!(control && control.invalid && (control.touched || control.dirty)) ||
      !!this.serverErrors[name] ||
      !!this.serverErrors[serverKey]
    );
  }
}
