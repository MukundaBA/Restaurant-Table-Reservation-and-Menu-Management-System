import { Component } from '@angular/core';
import { Observable } from 'rxjs';
import { NotificationService, ToastMessage } from '../../../core/services/notification.service';

@Component({
  selector: 'app-toast-container',
  standalone: false,
  template: `
    <div
      class="toast-container position-fixed top-0 end-0 p-3"
      style="z-index: 1090; max-width: 390px; width: 100%;"
      aria-live="polite"
    >
      @for (toast of (toasts$ | async) ?? []; track toast.id) {
        <div
          class="toast show border-0 shadow mb-2 w-100"
          role="alert"
          [ngClass]="{
            'bg-success text-white': toast.type === 'success',
            'bg-danger text-white': toast.type === 'error',
            'bg-warning text-dark': toast.type === 'warning',
            'bg-primary text-white': toast.type === 'info',
          }"
        >
          <div class="d-flex align-items-start p-3 gap-2">
            <i
              class="bi fs-5 mt-1 flex-shrink-0"
              [ngClass]="{
                'bi-check-circle-fill': toast.type === 'success',
                'bi-x-octagon-fill': toast.type === 'error',
                'bi-exclamation-triangle-fill': toast.type === 'warning',
                'bi-info-circle-fill': toast.type === 'info',
              }"
            ></i>
            <div class="flex-grow-1 small">
              <div class="fw-semibold">{{ toast.title }}</div>
              <div>{{ toast.message }}</div>
            </div>
            <button
              type="button"
              class="btn-close flex-shrink-0"
              [class.btn-close-white]="toast.type !== 'warning'"
              aria-label="Close"
              (click)="dismiss(toast.id)"
            ></button>
          </div>
        </div>
      }
    </div>
  `,
})
export class ToastContainerComponent {
  readonly toasts$: Observable<ToastMessage[]>;

  constructor(private readonly notificationService: NotificationService) {
    this.toasts$ = this.notificationService.toasts$;
  }

  dismiss(id: number): void {
    this.notificationService.dismiss(id);
  }
}
