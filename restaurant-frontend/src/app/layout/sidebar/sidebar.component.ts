import { Component, EventEmitter, Input, Output } from '@angular/core';
import { environment } from '../../../environments/environment';

interface NavItem {
  label: string;
  route: string;
  icon: string;
  exact?: boolean;
}

interface NavGroup {
  title: string;
  items: NavItem[];
}

@Component({
  selector: 'app-sidebar',
  standalone: false,
  template: `
    @if (mobileOpen) {
      <div class="sidebar-backdrop d-lg-none" (click)="closeMobile.emit()"></div>
    }

    <aside class="rm-sidebar" [class.open]="mobileOpen" aria-label="Primary navigation">
      <div class="rm-brand">
        <div class="rm-brand-icon">
          <i class="bi bi-cup-hot-fill"></i>
        </div>
        <div>
          <div class="rm-brand-title">DineFlow</div>
          <div class="rm-brand-sub">Restaurant Manager</div>
        </div>
        <button
          type="button"
          class="btn btn-sm text-white-50 ms-auto d-lg-none"
          aria-label="Close navigation"
          (click)="closeMobile.emit()"
        >
          <i class="bi bi-x-lg"></i>
        </button>
      </div>

      <nav class="rm-nav">
        @for (group of navGroups; track group.title) {
          <div class="rm-nav-group">
            <div class="rm-nav-group-title">{{ group.title }}</div>
            @for (item of group.items; track item.route) {
              <a
                class="rm-nav-link"
                [routerLink]="item.route"
                routerLinkActive="active"
                [routerLinkActiveOptions]="{ exact: !!item.exact }"
                (click)="closeMobile.emit()"
              >
                <i class="bi" [ngClass]="item.icon"></i>
                <span>{{ item.label }}</span>
              </a>
            }
          </div>
        }
      </nav>

      <div class="rm-sidebar-footer">
        <div class="small text-white-50">Backend API</div>
        <div class="small text-light text-truncate" [title]="apiBaseUrl">
          <i class="bi bi-hdd-network me-1 text-warning"></i>{{ apiBaseUrl }}
        </div>
      </div>
    </aside>
  `,
  styles: `
    .rm-sidebar {
      position: fixed;
      top: 0;
      left: 0;
      bottom: 0;
      width: var(--rm-sidebar-width);
      background-color: var(--rm-sidebar-bg);
      color: var(--rm-sidebar-text);
      display: flex;
      flex-direction: column;
      z-index: 1040;
      transition: transform 0.25s ease;
    }

    .rm-brand {
      height: var(--rm-header-height);
      padding: 0 1.25rem;
      display: flex;
      align-items: center;
      gap: 0.75rem;
      border-bottom: 1px solid rgba(255, 255, 255, 0.08);
    }

    .rm-brand-icon {
      width: 38px;
      height: 38px;
      border-radius: 0.6rem;
      background-color: var(--rm-primary);
      color: #fff;
      display: flex;
      align-items: center;
      justify-content: center;
      font-size: 1.15rem;
      flex-shrink: 0;
    }

    .rm-brand-title {
      font-weight: 700;
      font-size: 1.05rem;
      color: #fff;
      line-height: 1.1;
    }

    .rm-brand-sub {
      font-size: 0.72rem;
      color: #a8a29e;
      margin-top: 0.15rem;
    }

    .rm-nav {
      flex: 1;
      overflow-y: auto;
      padding: 1rem 0.75rem;
    }

    .rm-nav-group {
      margin-bottom: 1.25rem;
    }

    .rm-nav-group-title {
      font-size: 0.68rem;
      font-weight: 600;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: #78716c;
      padding: 0 0.75rem;
      margin-bottom: 0.4rem;
    }

    .rm-nav-link {
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding: 0.6rem 0.75rem;
      border-radius: 0.5rem;
      color: var(--rm-sidebar-text);
      text-decoration: none;
      font-size: 0.9rem;
      font-weight: 500;
      margin-bottom: 0.15rem;
      transition: background-color 0.15s ease, color 0.15s ease;
    }

    .rm-nav-link i {
      font-size: 1.05rem;
      width: 1.25rem;
      text-align: center;
    }

    .rm-nav-link:hover {
      background-color: var(--rm-sidebar-surface);
      color: #fff;
    }

    .rm-nav-link.active {
      background-color: var(--rm-primary);
      color: #fff;
    }

    .rm-sidebar-footer {
      padding: 0.9rem 1.25rem;
      border-top: 1px solid rgba(255, 255, 255, 0.08);
      background-color: rgba(0, 0, 0, 0.15);
    }

    .sidebar-backdrop {
      position: fixed;
      inset: 0;
      background-color: rgba(28, 25, 23, 0.55);
      z-index: 1035;
    }

    @media (max-width: 991.98px) {
      .rm-sidebar {
        transform: translateX(-100%);
      }

      .rm-sidebar.open {
        transform: translateX(0);
      }
    }
  `,
})
export class SidebarComponent {
  @Input() mobileOpen = false;
  @Output() closeMobile = new EventEmitter<void>();
  readonly apiBaseUrl = environment.apiBaseUrl;

  readonly navGroups: NavGroup[] = [
    {
      title: 'Overview',
      items: [{ label: 'Dashboard', route: '/dashboard', icon: 'bi-speedometer2', exact: true }],
    },
    {
      title: 'Operations',
      items: [
        { label: 'Reservations', route: '/reservations', icon: 'bi-calendar2-week' },
        { label: 'Availability', route: '/reservations/availability', icon: 'bi-search', exact: true },
        { label: 'Dining Tables', route: '/dining-tables', icon: 'bi-grid-3x3-gap' },
        { label: 'Customers', route: '/customers', icon: 'bi-people' },
      ],
    },
    {
      title: 'Menu',
      items: [
        { label: 'Menu Categories', route: '/menu-categories', icon: 'bi-tags' },
        { label: 'Menu Items', route: '/menu-items', icon: 'bi-journal-richtext' },
      ],
    },
  ];
}
