import { NgModule } from '@angular/core';
import { SharedModule } from '../../shared/shared.module';
import { MenuCategoryListComponent } from './menu-category-list.component';
import { MenuCategoryFormComponent } from './menu-category-form.component';
import { MenuCategoryDetailComponent } from './menu-category-detail.component';

@NgModule({
  declarations: [
    MenuCategoryListComponent,
    MenuCategoryFormComponent,
    MenuCategoryDetailComponent,
  ],
  imports: [SharedModule],
  exports: [
    MenuCategoryListComponent,
    MenuCategoryFormComponent,
    MenuCategoryDetailComponent,
  ],
})
export class MenuCategoriesModule {}
