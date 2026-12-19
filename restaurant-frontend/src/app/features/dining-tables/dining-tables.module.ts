import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared.module';
import { DiningTableListComponent } from './dining-table-list.component';
import { DiningTableFormComponent } from './dining-table-form.component';
import { DiningTableDetailComponent } from './dining-table-detail.component';

@NgModule({
  declarations: [DiningTableListComponent, DiningTableFormComponent, DiningTableDetailComponent],
  imports: [SharedModule],
  exports: [DiningTableListComponent, DiningTableFormComponent, DiningTableDetailComponent],
})
export class DiningTablesModule {}
