import { HttpErrorResponse, HttpInterceptorFn, HttpResponse } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, finalize, tap, throwError } from 'rxjs';
import { LoggerService } from '../services/logger.service';

export const httpLoggingInterceptor: HttpInterceptorFn = (request, next) => {
  const logger = inject(LoggerService);
  const startedAt = Date.now();
  let status = 0;

  return next(request).pipe(
    tap({ next: event => { if (event instanceof HttpResponse) status = event.status; } }),
    catchError((error: unknown) => {
      if (error instanceof HttpErrorResponse) status = error.status;
      logger.warn('HTTP request failed', { method: request.method, url: request.url, status });
      return throwError(() => error);
    }),
    finalize(() => logger.info('HTTP request completed', {
      method: request.method, url: request.url, status, durationMs: Date.now() - startedAt
    }))
  );
};
