import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-loading-spinner',
  standalone: false,
  template: `
    <div class="d-flex flex-column align-items-center justify-content-center py-5 text-muted">
      <div class="spinner-border" style="color: var(--rm-primary);" role="status">
        <span class="visually-hidden">Loading...</span>
      </div>
      @if (message) {
        <p class="mt-3 mb-0 small">{{ message }}</p>
      }
    </div>
  `,
})
export class LoadingSpinnerComponent {
  @Input() message = 'Loading data...';
}
