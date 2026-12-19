import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DiningTable } from '../models/dining-table.model';

@Injectable({
  providedIn: 'root',
})
export class DiningTableService {
  private readonly baseUrl = `${environment.apiBaseUrl}/dining-tables`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<DiningTable[]> {
    return this.http.get<DiningTable[]>(this.baseUrl);
  }

  getById(id: number): Observable<DiningTable> {
    return this.http.get<DiningTable>(`${this.baseUrl}/${id}`);
  }

  create(table: Omit<DiningTable, 'tableId'>): Observable<DiningTable> {
    return this.http.post<DiningTable>(this.baseUrl, table);
  }

  update(id: number, table: DiningTable): Observable<DiningTable> {
    return this.http.put<DiningTable>(`${this.baseUrl}/${id}`, {
      tableId: id,
      tableNumber: table.tableNumber,
      seatingCapacity: table.seatingCapacity,
      sectionName: table.sectionName,
      tableStatus: table.tableStatus,
    });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
