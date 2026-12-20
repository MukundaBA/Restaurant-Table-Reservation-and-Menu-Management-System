import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { ActivatedRoute, Router } from '@angular/router';
import { DiningTableStatus } from '../../core/models/dining-table.model';
import { DiningTableService } from '../../core/services/dining-table.service';
import { NotificationService } from '../../core/services/notification.service';
import { parseApiError } from '../../core/utils/error-helper';

@Component({
  selector: 'app-dining-table-form',
  standalone: false,
  templateUrl: './dining-table-form.component.html',
})
export class DiningTableFormComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  form: FormGroup;
  tableId: number | null = null;
  isEditMode = false;
  loading = false;
  submitting = false;
  errorMessage = '';
  serverErrors: Record<string, string> = {};
  existingSections: string[] = [];

  constructor(
    private readonly fb: FormBuilder,
    private readonly route: ActivatedRoute,
    private readonly router: Router,
    private readonly tableService: DiningTableService,
    private readonly notification: NotificationService,
  ) {
    this.form = this.fb.group({
      tableNumber: ['', [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
      seatingCapacity: ['', [Validators.required, Validators.min(1), Validators.pattern(/^\d+$/)]],
      sectionName: ['', [Validators.required, Validators.maxLength(100), Validators.pattern(/\S+/)]],
      tableStatus: ['AVAILABLE', [Validators.required]],
    });
  }

  ngOnInit(): void {
    this.tableService.getAll().subscribe({
      next: (tables) => {
        this.existingSections = Array.from(new Set(tables.map((t) => t.sectionName))).sort();
        this.cdr.markForCheck();
      },
    });

    const idParam = this.route.snapshot.paramMap.get('id');
    if (idParam) {
      this.tableId = Number(idParam);
      this.isEditMode = true;
      this.loadTable(this.tableId);
    }
  }

  loadTable(id: number): void {
    this.loading = true;
    this.errorMessage = '';
    this.tableService.getById(id).subscribe({
      next: (table) => {
        this.form.patchValue({
          tableNumber: table.tableNumber,
          seatingCapacity: table.seatingCapacity,
          sectionName: table.sectionName,
          tableStatus: (table.tableStatus || 'AVAILABLE').toUpperCase(),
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
      tableNumber: Number(raw.tableNumber),
      seatingCapacity: Number(raw.seatingCapacity),
      sectionName: String(raw.sectionName).trim(),
      tableStatus: raw.tableStatus as DiningTableStatus,
    };

    this.submitting = true;
    const request$ =
      this.isEditMode && this.tableId
        ? this.tableService.update(this.tableId, { tableId: this.tableId, ...payload })
        : this.tableService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.notification.success(
          this.isEditMode
            ? `Table ${saved.tableNumber} updated.`
            : `Table ${saved.tableNumber} created.`,
        );
        this.submitting = false;
        this.cdr.markForCheck();
        this.router.navigate(['/dining-tables']);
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
