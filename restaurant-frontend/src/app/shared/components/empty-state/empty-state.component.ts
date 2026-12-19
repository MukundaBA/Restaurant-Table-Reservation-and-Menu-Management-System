import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-empty-state',
  standalone: false,
  template: `
    <div class="text-center py-5 px-3">
      <div
        class="d-inline-flex align-items-center justify-content-center rounded-circle mb-3"
        style="width: 56px; height: 56px; background-color: var(--rm-primary-soft); color: var(--rm-primary);"
      >
        <i class="bi fs-4" [ngClass]="icon"></i>
      </div>
      <h5 class="fw-semibold mb-1">{{ title }}</h5>
      <p class="text-muted small mb-3 mx-auto" style="max-width: 420px;">{{ description }}</p>
      <ng-content></ng-content>
    </div>
  `,
})
export class EmptyStateComponent {
  @Input() icon = 'bi-inbox';
  @Input() title = 'No records found';
  @Input() description = 'Try adjusting your filters or create a new record.';
}
