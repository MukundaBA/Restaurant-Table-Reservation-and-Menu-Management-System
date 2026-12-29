import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Customer } from '../models/customer.model';

@Injectable({
  providedIn: 'root',
})
export class CustomerService {
  private readonly baseUrl = `${environment.apiBaseUrl}/customers`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<Customer[]> {
    return this.http.get<Customer[]>(this.baseUrl);
  }

  getById(id: number): Observable<Customer> {
    return this.http.get<Customer>(`${this.baseUrl}/${id}`);
  }

  create(customer: Omit<Customer, 'customerId'>): Observable<Customer> {
    return this.http.post<Customer>(this.baseUrl, {
      customerName: customer.customerName,
      phone: customer.phone,
      email: customer.email || null,
      notes: customer.notes || null,
      emailNotificationsEnabled: customer.emailNotificationsEnabled ?? true,
    });
  }

  update(id: number, customer: Customer): Observable<Customer> {
    return this.http.put<Customer>(`${this.baseUrl}/${id}`, {
      customerId: id,
      customerName: customer.customerName,
      phone: customer.phone,
      email: customer.email || null,
      notes: customer.notes || null,
      emailNotificationsEnabled: customer.emailNotificationsEnabled ?? true,
    });
  }

  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }
}
