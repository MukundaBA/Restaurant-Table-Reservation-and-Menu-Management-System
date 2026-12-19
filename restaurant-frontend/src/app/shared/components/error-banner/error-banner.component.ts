import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-error-banner',
  standalone: false,
  template: `
    @if (message) {
      <div class="alert alert-danger d-flex flex-wrap align-items-start gap-3 mb-4" role="alert">
        <i class="bi bi-exclamation-octagon-fill fs-5 mt-1 flex-shrink-0"></i>
        <div class="flex-grow-1 error-banner-content">
          <div class="fw-semibold">{{ title }}</div>
          <div class="small mt-1">{{ message }}</div>
          @if (fieldErrors.length > 0) {
            <ul class="small mb-0 mt-2 ps-3">
              @for (item of fieldErrors; track item.field) {
                <li><strong>{{ item.field }}:</strong> {{ item.message }}</li>
              }
            </ul>
          }
        </div>
        @if (showRetry) {
          <button type="button" class="btn btn-sm btn-outline-danger flex-shrink-0" (click)="retry.emit()">
            <i class="bi bi-arrow-clockwise me-1"></i>Retry
          </button>
        }
        @if (dismissible) {
          <button type="button" class="btn-close" aria-label="Close" (click)="dismiss.emit()"></button>
        }
      </div>
    }
  `,
  styles: `
    .error-banner-content {
      min-width: 0;
      overflow-wrap: anywhere;
    }
  `,
})
export class ErrorBannerComponent {
  @Input() title = 'Something went wrong';
  @Input() message = '';
  @Input() validationErrors: Record<string, string> = {};
  @Input() showRetry = false;
  @Input() dismissible = false;

  @Output() retry = new EventEmitter<void>();
  @Output() dismiss = new EventEmitter<void>();

  get fieldErrors(): Array<{ field: string; message: string }> {
    return Object.entries(this.validationErrors ?? {}).map(([field, message]) => ({ field, message }));
  }
}
