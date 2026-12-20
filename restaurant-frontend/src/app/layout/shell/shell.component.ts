import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { DiningTableService } from '../../core/services/dining-table.service';

@Component({
  selector: 'app-shell',
  standalone: false,
  template: `
    <div class="rm-shell">
      <app-sidebar [mobileOpen]="mobileSidebarOpen" (closeMobile)="mobileSidebarOpen = false"></app-sidebar>

      <div class="rm-main">
        <app-header
          [apiConnected]="apiConnected"
          (toggleSidebar)="mobileSidebarOpen = !mobileSidebarOpen"
        ></app-header>

        <main class="rm-content">
          <router-outlet></router-outlet>
        </main>
      </div>
    </div>

    <app-toast-container></app-toast-container>
    <app-confirm-dialog></app-confirm-dialog>
  `,
  styles: `
    .rm-shell {
      min-height: 100vh;
      display: flex;
    }

    .rm-main {
      flex: 1;
      min-width: 0;
      margin-left: var(--rm-sidebar-width);
      display: flex;
      flex-direction: column;
      min-height: 100vh;
    }

    .rm-content {
      flex: 1;
      padding: 1.5rem;
      max-width: 1440px;
      width: 100%;
      margin: 0 auto;
    }

    @media (max-width: 991.98px) {
      .rm-main {
        margin-left: 0;
      }
    }

    @media (max-width: 575.98px) {
      .rm-content {
        padding: 1rem;
      }
    }
  `,
})
export class ShellComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  mobileSidebarOpen = false;
  apiConnected: boolean | null = null;

  constructor(private readonly tableService: DiningTableService) {}

  ngOnInit(): void {
    this.checkConnectivity();
  }

  private checkConnectivity(): void {
    this.tableService.getAll().subscribe({
      next: () => {
        this.apiConnected = true;
        this.cdr.markForCheck();
      },
      error: () => {
        this.apiConnected = false;
        this.cdr.markForCheck();
      },
    });
  }
}
