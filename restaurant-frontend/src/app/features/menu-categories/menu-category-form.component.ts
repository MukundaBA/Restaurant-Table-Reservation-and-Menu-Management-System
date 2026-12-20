import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { MenuCategoryService } from '../../core/services/menu-category.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-menu-category-form',
  standalone: false,
  templateUrl: './menu-category-form.component.html',
})
export class MenuCategoryFormComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  form: FormGroup;
  categoryId: number | null = null;
  isEditMode = false;
  loading = false;
  submitting = false;
  errorMessage = '';
  serverErrors: Record<string, string> = {};

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly categoryService: MenuCategoryService,
    private readonly notification: NotificationService,
  ) {
    this.form = this.fb.group({
      categoryName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S+/)]],
      description: ['', [Validators.maxLength(500)]],
      active: [true, [Validators.required]],
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.categoryId = Number(idParam);
      this.isEditMode = true;
      this.loadCategory(this.categoryId);
    }
  }

  loadCategory(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.categoryService.getById(id).subscribe({
      next: (category) => {
        this.form.patchValue({
          categoryName: category.categoryName,
          description: category.description ?? '',
          active: category.active,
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
      categoryName: String(raw.categoryName).trim(),
      description: String(raw.description ?? '').trim() || null,
      active: Boolean(raw.active),
    };

    this.submitting = true;
    const request$ =
      this.isEditMode && this.categoryId
        ? this.categoryService.update(this.categoryId, { categoryId: this.categoryId, ...payload })
        : this.categoryService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.notification.success(
          this.isEditMode
            ? `Category "${saved.categoryName}" updated.`
            : `Category "${saved.categoryName}" created.`,
        );
        this.submitting = false;
        this.cdr.markForCheck();
        this.router.navigate(['/menu-categories']);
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
    return !!(control && control.invalid && (control.touched || control.dirty)) || !!this.serverErrors[name];
  }
}
