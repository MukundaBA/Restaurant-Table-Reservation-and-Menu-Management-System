import { NgModule } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule, ReactiveFormsModule } from '@angular/forms';
import { RouterModule } from '@angular/router';
import { StatusBadgeComponent } from './components/status-badge/status-badge.component';
import { LoadingSpinnerComponent } from './components/loading-spinner/loading-spinner.component';
import { ErrorBannerComponent } from './components/error-banner/error-banner.component';
import { EmptyStateComponent } from './components/empty-state/empty-state.component';
import { SearchBarComponent } from './components/search-bar/search-bar.component';
import { PaginationComponent } from './components/pagination/pagination.component';
import { ConfirmDialogComponent } from './components/confirm-dialog/confirm-dialog.component';
import { ToastContainerComponent } from './components/toast-container/toast-container.component';
import { TimeFormatPipe } from './pipes/time-format.pipe';

const SHARED_DECLARATIONS = [
  StatusBadgeComponent,
  LoadingSpinnerComponent,
  ErrorBannerComponent,
  EmptyStateComponent,
  SearchBarComponent,
  PaginationComponent,
  ConfirmDialogComponent,
  ToastContainerComponent,
  TimeFormatPipe,
];

@NgModule({
  declarations: SHARED_DECLARATIONS,
  imports: [CommonModule, FormsModule, ReactiveFormsModule, RouterModule],
  exports: [CommonModule, FormsModule, ReactiveFormsModule, RouterModule, ...SHARED_DECLARATIONS],
})
export class SharedModule {}
