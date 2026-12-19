import { HttpErrorResponse } from '@angular/common/http';
import { environment } from '../../../environments/environment';
import { parseApiError } from './error-helper';

describe('parseApiError', () => {
  it('uses the configured API URL for connectivity errors', () => {
    const error = new HttpErrorResponse({ status: 0 });

    expect(parseApiError(error).message).toContain(environment.apiBaseUrl);
  });
});
