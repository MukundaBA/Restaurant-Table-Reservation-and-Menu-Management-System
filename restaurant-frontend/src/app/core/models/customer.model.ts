export interface Customer {
  customerId?: number;
  customerName: string;
  phone: string;
  email?: string | null;
  notes?: string | null;
  emailNotificationsEnabled?: boolean;
}

export const CUSTOMER_PHONE_REGEX = /^[+]?[0-9](?:[ -]?[0-9]){6,14}$/;
export const CUSTOMER_EMAIL_REGEX =
  /^[^@\s.]+(?:\.[^@\s.]+)*@[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?(?:\.[a-zA-Z0-9](?:[a-zA-Z0-9-]{0,61}[a-zA-Z0-9])?)+$/;
