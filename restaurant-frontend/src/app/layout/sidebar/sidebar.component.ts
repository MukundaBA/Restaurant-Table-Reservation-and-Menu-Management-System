import { Component } from '@angular/core';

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
    <aside class="rm-sidebar" aria-label="Primary navigation">
      <div class="rm-brand">
        <div class="rm-brand-icon">
          <i class="bi bi-cup-hot-fill"></i>
        </div>
        <div>
          <div class="rm-brand-title">DineFlow</div>
          <div class="rm-brand-sub">Restaurant Manager</div>
        </div>
      </div>

      <nav class="rm-nav" aria-label="Sections">
        @for (group of navGroups; track group.title) {
          <div class="rm-nav-group">
            @for (item of group.items; track item.route) {
              <a
                class="rm-nav-link"
                [routerLink]="item.route"
                routerLinkActive="active"
                [routerLinkActiveOptions]="{ exact: !!item.exact }"
              >
                <i class="bi" [ngClass]="item.icon"></i>
                <span>{{ item.label }}</span>
              </a>
            }
          </div>
        }
      </nav>
    </aside>
  `,
  styles: `
    :host {
      display: block;
      position: sticky;
      top: 0;
      z-index: 1040;
    }

    .rm-sidebar {
      min-height: var(--rm-nav-height);
      background-color: var(--rm-sidebar-bg);
      color: var(--rm-sidebar-text);
      display: flex;
      align-items: center;
      padding: 0 1.25rem;
      border-bottom: 1px solid rgba(247, 239, 231, 0.12);
      box-shadow: 0 4px 16px rgba(43, 37, 45, 0.16);
    }

    .rm-brand {
      flex: 0 0 auto;
      display: flex;
      align-items: center;
      gap: 0.75rem;
      padding-right: 1.25rem;
      margin-right: 0.5rem;
      border-right: 1px solid rgba(247, 239, 231, 0.18);
    }

    .rm-brand-icon {
      width: 38px;
      height: 38px;
      border-radius: 0.6rem;
      background-color: var(--rm-accent);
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
      color: rgba(247, 239, 231, 0.72);
      margin-top: 0.15rem;
    }

    .rm-nav {
      display: flex;
      flex: 1 1 auto;
      align-items: center;
      gap: 0.35rem;
      min-width: 0;
      overflow-x: auto;
      overflow-y: hidden;
      padding: 0.55rem 0;
      scrollbar-width: none;
    }

    .rm-nav::-webkit-scrollbar {
      display: none;
    }

    .rm-nav-group {
      display: flex;
      flex: 0 0 auto;
      align-items: center;
      gap: 0.2rem;
    }

    .rm-nav-group-title {
      display: none;
    }

    .rm-nav-group + .rm-nav-group {
      border-left: 1px solid rgba(247, 239, 231, 0.18);
      padding-left: 0.5rem;
    }

    .rm-nav-link {
      display: flex;
      align-items: center;
      gap: 0.45rem;
      padding: 0.55rem 0.65rem;
      border-radius: 0.6rem;
      color: var(--rm-sidebar-text);
      text-decoration: none;
      font-size: 0.84rem;
      font-weight: 500;
      white-space: nowrap;
      transition: background-color 0.15s ease, color 0.15s ease, transform 0.15s ease;
    }

    .rm-nav-link i {
      font-size: 0.95rem;
      width: 1rem;
      text-align: center;
    }

    .rm-nav-link:hover {
      background-color: rgba(247, 239, 231, 0.12);
      color: #fff;
    }

    .rm-nav-link.active {
      background-color: var(--rm-primary);
      color: #fff;
    }

    @media (max-width: 767.98px) {
      .rm-sidebar {
        padding: 0 0.5rem;
      }

      .rm-brand {
        gap: 0.5rem;
        padding-right: 0.75rem;
        margin-right: 0.25rem;
      }

      .rm-brand-icon {
        width: 34px;
        height: 34px;
      }

      .rm-brand-sub {
        display: none;
      }

      .rm-nav-link {
        padding-inline: 0.55rem;
      }
    }
  `,
})
export class SidebarComponent {
  readonly navGroups: NavGroup[] = [
    {
      title: 'Overview',
      items: [{ label: 'Overview', route: '/dashboard', icon: 'bi-speedometer2', exact: true }],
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
