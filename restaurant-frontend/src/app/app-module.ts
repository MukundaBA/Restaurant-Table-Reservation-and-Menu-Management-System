import { NgModule, provideBrowserGlobalErrorListeners } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { provideHttpClient, withInterceptors } from '@angular/common/http';

import { AppRoutingModule } from './app-routing-module';
import { App } from './app';
import { SharedModule } from './shared/shared.module';
import { DashboardModule } from './features/dashboard/dashboard.module';
import { MenuCategoriesModule } from './features/menu-categories/menu-categories.module';
import { MenuItemsModule } from './features/menu-items/menu-items.module';
import { DiningTablesModule } from './features/dining-tables/dining-tables.module';
import { CustomersModule } from './features/customers/customers.module';
import { ShellComponent } from './layout/shell/shell.component';
import { SidebarComponent } from './layout/sidebar/sidebar.component';
import { HeaderComponent } from './layout/header/header.component';
import { StagePlaceholderComponent } from './layout/stage-placeholder/stage-placeholder.component';
import { apiErrorInterceptor } from './core/interceptors/api-error.interceptor';
import { ReservationsModule } from './features/reservations/reservations.module';

@NgModule({
  declarations: [
    App,
    ShellComponent,
    SidebarComponent,
    HeaderComponent,
    StagePlaceholderComponent,
  ],
  imports: [
    BrowserModule,
    SharedModule,
    DashboardModule,
    MenuCategoriesModule,
    MenuItemsModule,
    DiningTablesModule,
    CustomersModule,
    ReservationsModule,
    AppRoutingModule,
  ],
  providers: [
    provideBrowserGlobalErrorListeners(),
    provideHttpClient(withInterceptors([apiErrorInterceptor])),
  ],
  bootstrap: [App],
})
export class AppModule {}
