import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
import { StagePlaceholderComponent } from './layout/stage-placeholder/stage-placeholder.component';
import { DashboardComponent } from './features/dashboard/dashboard.component';
import { MenuCategoryListComponent } from './features/menu-categories/menu-category-list.component';
import { MenuCategoryFormComponent } from './features/menu-categories/menu-category-form.component';
import { MenuCategoryDetailComponent } from './features/menu-categories/menu-category-detail.component';
import { MenuItemListComponent } from './features/menu-items/menu-item-list.component';
import { MenuItemFormComponent } from './features/menu-items/menu-item-form.component';
import { MenuItemDetailComponent } from './features/menu-items/menu-item-detail.component';
import { DiningTableListComponent } from './features/dining-tables/dining-table-list.component';
import { DiningTableFormComponent } from './features/dining-tables/dining-table-form.component';
import { DiningTableDetailComponent } from './features/dining-tables/dining-table-detail.component';
import { CustomerListComponent } from './features/customers/customer-list.component';
import { CustomerFormComponent } from './features/customers/customer-form.component';
import { CustomerDetailComponent } from './features/customers/customer-detail.component';

const routes: Routes = [
  { path: '', redirectTo: 'dashboard', pathMatch: 'full' },
  {
    path: 'dashboard',
    component: DashboardComponent,
  },
  { path: 'menu-categories', component: MenuCategoryListComponent },
  { path: 'menu-categories/new', component: MenuCategoryFormComponent },
  { path: 'menu-categories/:id/edit', component: MenuCategoryFormComponent },
  { path: 'menu-categories/:id', component: MenuCategoryDetailComponent },
  { path: 'menu-items', component: MenuItemListComponent },
  { path: 'menu-items/new', component: MenuItemFormComponent },
  { path: 'menu-items/:id/edit', component: MenuItemFormComponent },
  { path: 'menu-items/:id', component: MenuItemDetailComponent },
  { path: 'dining-tables', component: DiningTableListComponent },
  { path: 'dining-tables/new', component: DiningTableFormComponent },
  { path: 'dining-tables/:id/edit', component: DiningTableFormComponent },
  { path: 'dining-tables/:id', component: DiningTableDetailComponent },
  { path: 'customers', component: CustomerListComponent },
  { path: 'customers/new', component: CustomerFormComponent },
  { path: 'customers/:id/edit', component: CustomerFormComponent },
  { path: 'customers/:id', component: CustomerDetailComponent },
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
