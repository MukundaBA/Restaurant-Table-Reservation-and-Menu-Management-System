import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared.module';
import { MenuItemListComponent } from './menu-item-list.component';
import { MenuItemFormComponent } from './menu-item-form.component';
import { MenuItemDetailComponent } from './menu-item-detail.component';

@NgModule({
  declarations: [MenuItemListComponent, MenuItemFormComponent, MenuItemDetailComponent],
  imports: [SharedModule],
  exports: [MenuItemListComponent, MenuItemFormComponent, MenuItemDetailComponent],
})
export class MenuItemsModule {}
