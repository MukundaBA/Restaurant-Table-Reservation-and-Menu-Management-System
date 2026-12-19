import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { catchError, throwError } from 'rxjs';
import { parseApiError } from '../utils/error-helper';

export const apiErrorInterceptor: HttpInterceptorFn = (req, next) => {
  const jsonReq = req.headers.has('Accept')
    ? req
    : req.clone({ setHeaders: { Accept: 'application/json' } });

  return next(jsonReq).pipe(
    catchError((error: HttpErrorResponse) => {
      const parsed = parseApiError(error);
      console.error(`[API ${parsed.status}] ${req.method} ${req.url}: ${parsed.message}`);
      return throwError(() => error);
    }),
  );
};
