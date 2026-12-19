import { Component } from '@angular/core';
import { ActivatedRoute } from '@angular/router';

@Component({
  selector: 'app-stage-placeholder',
  standalone: false,
  template: `
    <div class="rm-page-header">
      <div>
        <h1 class="rm-page-title">{{ title }}</h1>
        <p class="rm-page-subtitle">{{ subtitle }}</p>
      </div>
    </div>

    <div class="rm-card">
      <app-empty-state
        [icon]="icon"
        [title]="title + ' — Ready for integration'"
        [description]="
          'This route and its typed Angular service are configured. The full feature view will be built in ' +
          stage +
          '.'
        "
      >
        <div class="small text-muted">
          Configured endpoint: <code>{{ endpoint }}</code>
        </div>
      </app-empty-state>
    </div>
  `,
})
export class StagePlaceholderComponent {
  readonly title: string;
  readonly subtitle: string;
  readonly icon: string;
  readonly stage: string;
  readonly endpoint: string;

  constructor(route: ActivatedRoute) {
    const data = route.snapshot.data;
    this.title = data['title'] ?? 'Module';
    this.subtitle = data['subtitle'] ?? 'Restaurant Management System';
    this.icon = data['icon'] ?? 'bi-layers';
    this.stage = data['stage'] ?? 'a subsequent stage';
    this.endpoint = data['endpoint'] ?? '/api';
  }
}
