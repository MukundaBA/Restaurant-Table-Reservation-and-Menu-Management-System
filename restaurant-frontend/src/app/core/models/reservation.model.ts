import { Customer } from './customer.model';
import { DiningTable } from './dining-table.model';

export type ReservationStatus = 'CONFIRMED' | 'CANCELLED' | 'CHECKED_IN';

export interface Reservation {
  reservationId?: number;
  reservationCode?: string;
  customer: Partial<Customer> & { customerId: number };
  diningTable: Partial<DiningTable> & { tableId: number };
  reservationDate: string;
  startTime: string;
  endTime: string;
  guestCount: number;
  status?: ReservationStatus;
  specialRequest?: string | null;
  reminderSentAt?: string | null;
}

export interface NotificationStatus {
  enabled: boolean;
  smtpConfigured: boolean;
  leadMinutes: number;
  checkIntervalMs: number;
  fromAddress: string;
}

export interface AvailabilityQuery {
  reservationDate: string;
  startTime: string;
  endTime: string;
  guestCount: number;
}
