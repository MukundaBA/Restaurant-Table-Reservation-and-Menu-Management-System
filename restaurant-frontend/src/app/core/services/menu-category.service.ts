import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { MenuCategory } from '../models/menu-category.model';

@Injectable({
  providedIn: 'root',
})
export class MenuCategoryService {
  private readonly baseUrl = `${environment.apiBaseUrl}/menu-categories`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<MenuCategory[]> {
    return this.http.get<MenuCategory[]>(this.baseUrl);
  }

  getById(id: number): Observable<MenuCategory> {
    return this.http.get<MenuCategory>(`${this.baseUrl}/${id}`);
  }

  create(category: Omit<MenuCategory, 'categoryId'>): Observable<MenuCategory> {
    return this.http.post<MenuCategory>(this.baseUrl, category);
  }

  update(id: number, category: MenuCategory): Observable<MenuCategory> {
    return this.http.put<MenuCategory>(`${this.baseUrl}/${id}`, {
      categoryId: id,
      categoryName: category.categoryName,
      description: category.description ?? null,
      active: category.active,
    });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
