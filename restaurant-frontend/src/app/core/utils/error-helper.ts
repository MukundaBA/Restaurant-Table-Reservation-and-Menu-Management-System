import { HttpErrorResponse } from '@angular/common/http';
import { ApiErrorResponse } from '../models/api-error.model';

export interface ParsedApiError {
  status: number;
  message: string;
  validationErrors: Record<string, string>;
}

export function parseApiError(error: unknown): ParsedApiError {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return {
        status: 0,
        message: 'Unable to reach the server at localhost:8081. Ensure the Spring Boot backend is running.',
        validationErrors: {},
      };
    }

    const body = error.error as Partial<ApiErrorResponse> | string | null;

    if (typeof body === 'string' && body.trim().length > 0) {
      return {
        status: error.status,
        message: body,
        validationErrors: {},
      };
    }

    if (body && typeof body === 'object') {
      const validationErrors =
        body.validationErrors && typeof body.validationErrors === 'object' ? body.validationErrors : {};
      const fieldMessages = Object.values(validationErrors);
      const message =
        body.message?.trim() ||
        (fieldMessages.length > 0 ? fieldMessages[0] : '') ||
        body.error ||
        `Request failed with status ${error.status}`;

      return {
        status: body.status ?? error.status,
        message,
        validationErrors,
      };
    }

    return {
      status: error.status,
      message: error.message || `Request failed with status ${error.status}`,
      validationErrors: {},
    };
  }

  if (error instanceof Error) {
    return {
      status: -1,
      message: error.message,
      validationErrors: {},
    };
  }

  return {
    status: -1,
    message: 'An unexpected error occurred.',
    validationErrors: {},
  };
}
