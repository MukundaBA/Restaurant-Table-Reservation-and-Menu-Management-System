import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  standalone: false,
  template: `
    <span class="rm-badge" [ngClass]="badgeClass">
      @if (icon) {
        <i class="bi" [ngClass]="icon"></i>
      }
      {{ label }}
    </span>
  `,
})
export class StatusBadgeComponent {
  @Input() status: string | boolean | null | undefined = '';

  get normalized(): string {
    if (typeof this.status === 'boolean') {
      return this.status ? 'ACTIVE' : 'INACTIVE';
    }
    return String(this.status ?? '').toUpperCase().trim();
  }

  get label(): string {
    switch (this.normalized) {
      case 'CHECKED_IN':
        return 'Checked In';
      case 'CONFIRMED':
        return 'Confirmed';
      case 'CANCELLED':
        return 'Cancelled';
      case 'AVAILABLE':
        return 'Available';
      case 'UNAVAILABLE':
        return 'Unavailable';
      case 'MAINTENANCE':
        return 'Maintenance';
      case 'OCCUPIED':
        return 'Occupied';
      case 'ACTIVE':
        return 'Active';
      case 'INACTIVE':
        return 'Inactive';
      case 'OVERDUE':
        return 'Overdue';
      default:
        return this.normalized || 'Unknown';
    }
  }

  get badgeClass(): string {
    switch (this.normalized) {
      case 'AVAILABLE':
      case 'ACTIVE':
      case 'CHECKED_IN':
        return 'rm-badge-success';
      case 'CONFIRMED':
        return 'rm-badge-info';
      case 'MAINTENANCE':
      case 'OVERDUE':
      case 'OCCUPIED':
        return 'rm-badge-warning';
      case 'CANCELLED':
      case 'UNAVAILABLE':
        return 'rm-badge-danger';
      default:
        return 'rm-badge-neutral';
    }
  }

  get icon(): string {
    switch (this.normalized) {
      case 'CHECKED_IN':
        return 'bi-check2-circle';
      case 'CONFIRMED':
        return 'bi-calendar-check';
      case 'CANCELLED':
        return 'bi-x-circle';
      case 'AVAILABLE':
      case 'ACTIVE':
        return 'bi-circle-fill';
      case 'MAINTENANCE':
        return 'bi-tools';
      case 'UNAVAILABLE':
      case 'INACTIVE':
        return 'bi-slash-circle';
      case 'OVERDUE':
        return 'bi-exclamation-triangle';
      default:
        return '';
    }
  }
}
