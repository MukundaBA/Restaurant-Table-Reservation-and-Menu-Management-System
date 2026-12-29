import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { CUSTOMER_EMAIL_REGEX, CUSTOMER_PHONE_REGEX } from '../../core/models/customer.model';
import { CustomerService } from '../../core/services/customer.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-customer-form',
  standalone: false,
  templateUrl: './customer-form.component.html',
})
export class CustomerFormComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  form: FormGroup;
  customerId: number | null = null;
  isEditMode = false;
  loading = false;
  submitting = false;
  errorMessage = '';
  serverErrors: Record<string, string> = {};

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly customerService: CustomerService,
    private readonly notification: NotificationService,
  ) {
    this.form = this.fb.group({
      customerName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S+/)]],
      phone: [
        '',
        [Validators.required, Validators.maxLength(20), Validators.pattern(CUSTOMER_PHONE_REGEX)],
      ],
      email: ['', [Validators.maxLength(254), Validators.pattern(CUSTOMER_EMAIL_REGEX)]],
      notes: ['', [Validators.maxLength(500)]],
      emailNotificationsEnabled: [true],
    });
  }

  ngOnInit(): void {
    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.customerId = Number(idParam);
      this.isEditMode = true;
      this.loadCustomer(this.customerId);
    }
  }

  loadCustomer(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.customerService.getById(id).subscribe({
      next: (customer) => {
        this.form.patchValue({
          customerName: customer.customerName,
          phone: customer.phone,
          email: customer.email ?? '',
          notes: customer.notes ?? '',
          emailNotificationsEnabled: customer.emailNotificationsEnabled ?? true,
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
      customerName: String(raw.customerName).trim(),
      phone: String(raw.phone).trim(),
      email: String(raw.email ?? '').trim() || null,
      notes: String(raw.notes ?? '').trim() || null,
      emailNotificationsEnabled: Boolean(raw.emailNotificationsEnabled),
    };

    this.submitting = true;
    const request$ =
      this.isEditMode && this.customerId
        ? this.customerService.update(this.customerId, { customerId: this.customerId, ...payload })
        : this.customerService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.notification.success(
          this.isEditMode
            ? `Customer "${saved.customerName}" updated.`
            : `Customer "${saved.customerName}" registered.`,
        );
        this.submitting = false;
        this.cdr.markForCheck();
        this.router.navigate(['/customers']);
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
