import { Component, EventEmitter, Input, Output } from '@angular/core';
import { environment } from '../../../environments/environment';

@Component({
  selector: 'app-header',
  standalone: false,
  template: `
    <header class="rm-header">
      <div class="d-flex align-items-center gap-3">
        <button
          type="button"
          class="btn btn-light border d-lg-none"
          aria-label="Open navigation menu"
          (click)="toggleSidebar.emit()"
        >
          <i class="bi bi-list fs-5"></i>
        </button>
        <div>
          <span class="fw-semibold text-dark">{{ currentDateLabel }}</span>
          <span class="text-muted small d-none d-sm-inline ms-2">Restaurant Operations</span>
        </div>
      </div>

      <div class="d-flex align-items-center gap-2">
        <span
          class="rm-badge"
          [ngClass]="apiConnected === true ? 'rm-badge-success' : apiConnected === false ? 'rm-badge-danger' : 'rm-badge-neutral'"
          [title]="apiStatusTitle"
        >
          <i
            class="bi"
            [ngClass]="
              apiConnected === true
                ? 'bi-check-circle-fill'
                : apiConnected === false
                  ? 'bi-wifi-off'
                  : 'bi-arrow-repeat'
            "
          ></i>
          <span class="d-none d-sm-inline">
            {{ apiConnected === true ? 'API Connected' : apiConnected === false ? 'API Offline' : 'Checking API' }}
          </span>
        </span>
        <a routerLink="/reservations/new" class="btn btn-sm btn-brand">
          <i class="bi bi-plus-lg me-1"></i>
          <span class="d-none d-sm-inline">New Reservation</span>
        </a>
      </div>
    </header>
  `,
  styles: `
    .rm-header {
      height: var(--rm-header-height);
      background-color: #ffffff;
      border-bottom: 1px solid var(--rm-border);
      padding: 0 1.5rem;
      display: flex;
      align-items: center;
      justify-content: space-between;
      position: sticky;
      top: 0;
      z-index: 1020;
    }

    @media (max-width: 575.98px) {
      .rm-header {
        padding: 0 1rem;
      }
    }
  `,
})
export class HeaderComponent {
  @Input() apiConnected: boolean | null = null;
  @Output() toggleSidebar = new EventEmitter<void>();
  readonly apiBaseUrl = environment.apiBaseUrl;

  readonly currentDateLabel = new Date().toLocaleDateString('en-US', {
    weekday: 'short',
    month: 'short',
    day: 'numeric',
    year: 'numeric',
  });

  get apiStatusTitle(): string {
    if (this.apiConnected === true) {
      return `Connected to Spring Boot backend at ${this.apiBaseUrl}`;
    }
    if (this.apiConnected === false) {
      return `Cannot reach Spring Boot backend at ${this.apiBaseUrl}`;
    }
    return 'Checking backend connectivity...';
  }
}
