import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared.module';
import { CustomerListComponent } from './customer-list.component';
import { CustomerFormComponent } from './customer-form.component';
import { CustomerDetailComponent } from './customer-detail.component';

@NgModule({
  declarations: [CustomerListComponent, CustomerFormComponent, CustomerDetailComponent],
  imports: [SharedModule],
  exports: [CustomerListComponent, CustomerFormComponent, CustomerDetailComponent],
})
export class CustomersModule {}
