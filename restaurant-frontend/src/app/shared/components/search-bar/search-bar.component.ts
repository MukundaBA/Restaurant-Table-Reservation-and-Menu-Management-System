import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-search-bar',
  standalone: false,
  template: `
    <div class="input-group">
      <span class="input-group-text bg-white border-end-0 text-muted">
        <i class="bi bi-search"></i>
      </span>
      <input
        type="text"
        class="form-control border-start-0 ps-0"
        [placeholder]="placeholder"
        [value]="value"
        [attr.aria-label]="placeholder"
        (input)="onInput($event)"
      />
      @if (value) {
        <button
          type="button"
          class="btn btn-outline-secondary"
          title="Clear search"
          aria-label="Clear search"
          (click)="clear()"
        >
          <i class="bi bi-x-lg"></i>
        </button>
      }
    </div>
  `,
})
export class SearchBarComponent {
  @Input() value = '';
  @Input() placeholder = 'Search...';
  @Output() valueChange = new EventEmitter<string>();

  onInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.value = input.value;
    this.valueChange.emit(this.value);
  }

  clear(): void {
    this.value = '';
    this.valueChange.emit('');
  }
}
