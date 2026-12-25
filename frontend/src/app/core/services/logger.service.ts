import { Injectable } from '@angular/core';
import { environment } from '../../../environments/environment';

@Injectable({ providedIn: 'root' })
export class LoggerService {
  debug(message: string, details?: unknown): void {
    if (!environment.production) console.debug('[FlashCampaign]', message, details ?? '');
  }
  info(message: string, details?: unknown): void {
    if (!environment.production) console.info('[FlashCampaign]', message, details ?? '');
  }
  warn(message: string, details?: unknown): void {
    console.warn('[FlashCampaign]', message, details ?? '');
  }
  error(message: string, details?: unknown): void {
    console.error('[FlashCampaign]', message, details ?? '');
  }
}
