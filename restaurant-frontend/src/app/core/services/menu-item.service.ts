import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { MenuItem } from '../models/menu-item.model';

@Injectable({
  providedIn: 'root',
})
export class MenuItemService {
  private readonly baseUrl = `${environment.apiBaseUrl}/menu-items`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<MenuItem[]> {
    return this.http.get<MenuItem[]>(this.baseUrl);
  }

  getById(id: number): Observable<MenuItem> {
    return this.http.get<MenuItem>(`${this.baseUrl}/${id}`);
  }

  create(item: Omit<MenuItem, 'itemId'>): Observable<MenuItem> {
    return this.http.post<MenuItem>(this.baseUrl, {
      itemName: item.itemName,
      description: item.description ?? null,
      category: { categoryId: item.category.categoryId },
      price: item.price,
      dietaryLabel: item.dietaryLabel ?? null,
      availabilityStatus: item.availabilityStatus,
    });
  }

  update(id: number, item: MenuItem): Observable<MenuItem> {
    return this.http.put<MenuItem>(`${this.baseUrl}/${id}`, {
      itemId: id,
      itemName: item.itemName,
      description: item.description ?? null,
      category: { categoryId: item.category.categoryId },
      price: item.price,
      dietaryLabel: item.dietaryLabel ?? null,
      availabilityStatus: item.availabilityStatus,
    });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
