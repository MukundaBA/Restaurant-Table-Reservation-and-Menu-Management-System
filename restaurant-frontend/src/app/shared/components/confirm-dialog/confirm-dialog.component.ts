import { Component } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ConfirmDialogService,
  ConfirmDialogState,
} from '../../../core/services/confirm-dialog.service';

@Component({
  selector: 'app-confirm-dialog',
  standalone: false,
  template: `
    @if (state$ | async; as state) {
      @if (state.isOpen) {
        <div
          class="modal fade show d-block"
          tabindex="-1"
          role="dialog"
          aria-modal="true"
          style="background-color: rgba(28, 25, 23, 0.5);"
          (click)="onCancel()"
        >
          <div class="modal-dialog modal-dialog-centered" (click)="$event.stopPropagation()">
            <div class="modal-content border-0 shadow-lg">
              <div class="modal-header border-0 pb-0">
                <h5 class="modal-title fw-semibold">{{ state.title }}</h5>
                <button type="button" class="btn-close" aria-label="Close" (click)="onCancel()"></button>
              </div>
              <div class="modal-body text-secondary">{{ state.message }}</div>
              <div class="modal-footer border-0 pt-0">
                <button type="button" class="btn btn-light" (click)="onCancel()">
                  {{ state.cancelLabel }}
                </button>
                <button
                  type="button"
                  class="btn"
                  [ngClass]="{
                    'btn-danger': state.variant === 'danger',
                    'btn-warning': state.variant === 'warning',
                    'btn-brand': state.variant === 'primary',
                  }"
                  (click)="onAccept()"
                >
                  {{ state.confirmLabel }}
                </button>
              </div>
            </div>
          </div>
        </div>
      }
    }
  `,
})
export class ConfirmDialogComponent {
  readonly state$: Observable<ConfirmDialogState>;

  constructor(private readonly confirmService: ConfirmDialogService) {
    this.state$ = this.confirmService.state$;
  }

  onAccept(): void {
    this.confirmService.accept();
  }

  onCancel(): void {
    this.confirmService.cancel();
  }
}
