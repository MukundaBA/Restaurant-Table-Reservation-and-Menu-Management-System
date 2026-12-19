import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { StagePlaceholderComponent } from './layout/stage-placeholder/stage-placeholder.component';

const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'dashboard',
    component: StagePlaceholderComponent,
    data: {
      title: 'Dashboard',
      subtitle: 'Restaurant overview & live KPIs',
      icon: 'bi-speedometer2',
      stage: 'Stage 2',
      endpoint: '/api/reservations, /api/dining-tables, /api/menu-categories, /api/menu-items, /api/customers',
    },
  },
  {
    path: 'menu-categories',
    component: StagePlaceholderComponent,
    data: {
      title: 'Menu Categories',
      subtitle: 'Organize starters, mains, desserts, and beverages',
      icon: 'bi-tags',
      stage: 'Stage 3',
      endpoint: '/api/menu-categories',
    },
  },
  {
    path: 'menu-items',
    component: StagePlaceholderComponent,
    data: {
      title: 'Menu Items',
      subtitle: 'Manage dishes, pricing, dietary labels, and availability',
      icon: 'bi-journal-richtext',
      stage: 'Stage 3',
      endpoint: '/api/menu-items',
    },
  },
  {
    path: 'dining-tables',
    component: StagePlaceholderComponent,
    data: {
      title: 'Dining Tables',
      subtitle: 'Configure seating capacity, sections, and table status',
      icon: 'bi-grid-3x3-gap',
      stage: 'Stage 4',
      endpoint: '/api/dining-tables',
    },
  },
  {
    path: 'customers',
    component: StagePlaceholderComponent,
    data: {
      title: 'Customers',
      subtitle: 'Register guests and view contact details',
      icon: 'bi-people',
      stage: 'Stage 5',
      endpoint: '/api/customers',
    },
  },
  {
    path: 'reservations/availability',
    component: StagePlaceholderComponent,
    data: {
      title: 'Table Availability',
      subtitle: 'Search open tables for a date, time window, and party size',
      icon: 'bi-search',
      stage: 'Stage 6',
      endpoint: '/api/reservations/availability',
    },
  },
  {
    path: 'reservations/new',
    component: StagePlaceholderComponent,
    data: {
      title: 'New Reservation',
      subtitle: 'Create a confirmed table booking',
      icon: 'bi-calendar-plus',
      stage: 'Stage 6',
      endpoint: 'POST /api/reservations',
    },
  },
  {
    path: 'reservations',
    component: StagePlaceholderComponent,
    data: {
      title: 'Reservations',
      subtitle: 'View bookings, check-in guests, and manage cancellations',
      icon: 'bi-calendar2-week',
      stage: 'Stage 6',
      endpoint: '/api/reservations',
    },
  },
  { path: '**', redirectTo: 'dashboard' },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule],
})
export class AppRoutingModule {}
