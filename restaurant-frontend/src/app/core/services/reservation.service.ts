import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DiningTable } from '../models/dining-table.model';
import { AvailabilityQuery, NotificationStatus, Reservation } from '../models/reservation.model';

@Injectable({
  providedIn: 'root',
})
export class ReservationService {
  private readonly baseUrl = `${environment.apiBaseUrl}/reservations`;

  constructor(private readonly http: HttpClient) {}

  getAll(): Observable<Reservation[]> {
    return this.http.get<Reservation[]>(this.baseUrl);
  }

  getById(id: number): Observable<Reservation> {
    return this.http.get<Reservation>(`${this.baseUrl}/${id}`);
  }

  create(reservation: Omit<Reservation, 'reservationId' | 'status'>): Observable<Reservation> {
    const payload: Record<string, unknown> = {
      customer: { customerId: reservation.customer.customerId },
      diningTable: { tableId: reservation.diningTable.tableId },
      reservationDate: reservation.reservationDate,
      startTime: reservation.startTime,
      endTime: reservation.endTime,
      guestCount: reservation.guestCount,
      specialRequest: reservation.specialRequest || null,
    };

    if (reservation.reservationCode?.trim()) {
      payload['reservationCode'] = reservation.reservationCode.trim();
    }

    return this.http.post<Reservation>(this.baseUrl, payload);
  }

  update(id: number, reservation: Reservation): Observable<Reservation> {
    return this.http.put<Reservation>(`${this.baseUrl}/${id}`, {
      reservationId: id,
      customer: { customerId: reservation.customer.customerId },
      diningTable: { tableId: reservation.diningTable.tableId },
      reservationDate: reservation.reservationDate,
      startTime: reservation.startTime,
      endTime: reservation.endTime,
      guestCount: reservation.guestCount,
      specialRequest: reservation.specialRequest || null,
    });
  }

  /**
   * Calls DELETE /api/reservations/{id}.
   * Backend retains the reservation record and sets its status to CANCELLED.
   */
  delete(id: number): Observable<void> {
    return this.http.delete<void>(`${this.baseUrl}/${id}`);
  }

  cancel(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.baseUrl}/${id}/cancel`, null);
  }

  checkIn(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.baseUrl}/${id}/check-in`, null);
  }

  sendReminder(id: number): Observable<Reservation> {
    return this.http.post<Reservation>(`${this.baseUrl}/${id}/send-reminder`, null);
  }

  getNotificationStatus(): Observable<NotificationStatus> {
    return this.http.get<NotificationStatus>(`${this.baseUrl}/notifications/status`);
  }

  checkAvailability(query: AvailabilityQuery): Observable<DiningTable[]> {
    const params = new HttpParams()
      .set('reservationDate', query.reservationDate)
      .set('startTime', query.startTime)
      .set('endTime', query.endTime)
      .set('guestCount', String(query.guestCount));

    return this.http.get<DiningTable[]>(`${this.baseUrl}/availability`, { params });
  }
}
