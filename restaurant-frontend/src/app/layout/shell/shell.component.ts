import { Component, OnInit, ChangeDetectorRef, inject } from '@angular/core';
import { DiningTableService } from '../../core/services/dining-table.service';

@Component({
  selector: 'app-shell',
  standalone: false,
  template: `
    <div class="rm-shell">
      <app-sidebar></app-sidebar>

      <div class="rm-main">
        <app-header [apiConnected]="apiConnected"></app-header>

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
      flex-direction: column;
    }

    .rm-main {
      flex: 1;
      min-width: 0;
      display: flex;
      flex-direction: column;
      min-height: 100vh;
    }

    .rm-content {
      flex: 1;
      padding: clamp(1rem, 2vw, 1.75rem);
      max-width: 1440px;
      width: 100%;
      margin: 0 auto;
    }
  `,
})
export class ShellComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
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
