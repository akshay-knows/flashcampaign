import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Redemption } from '../../core/models/api.models';
import { RedemptionApiService } from '../../core/services/redemption-api.service';

@Component({
  selector: 'fc-redemptions',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './redemptions.component.html'
})
export class RedemptionsComponent {
  private readonly api = inject(RedemptionApiService);
  private readonly fb = inject(FormBuilder);
  reservation: Redemption | null = null;
  loading = false;
  error = '';
  notice = '';
  private lastAttemptFingerprint = '';
  private lastAttemptIdempotencyKey = '';

  reserveForm = this.fb.nonNullable.group({
    customerId: ['', [Validators.required, Validators.maxLength(100)]],
    promoCode: ['', [Validators.required, Validators.maxLength(50)]],
    cartReference: ['', [Validators.required, Validators.maxLength(100)]],
    cartAmount: [1000, [Validators.required, Validators.min(0.01)]],
    currency: ['INR', [Validators.required, Validators.pattern(/^[A-Z]{3}$/)]]
  });

  lookupForm = this.fb.nonNullable.group({
    reservationCode: ['', Validators.required],
    customerId: ['', Validators.required]
  });

  reserve(): void {
    if (this.reserveForm.invalid) { this.reserveForm.markAllAsTouched(); return; }
    const raw = this.reserveForm.getRawValue();
    this.loading = true;
    this.error = '';
    this.notice = '';
    const request = { ...raw, cartAmount: Number(raw.cartAmount), currency: raw.currency.toUpperCase() };
    const fingerprint = JSON.stringify(request);
    if (fingerprint !== this.lastAttemptFingerprint) {
      this.lastAttemptFingerprint = fingerprint;
      this.lastAttemptIdempotencyKey = this.createIdempotencyKey();
    }
    this.api.reserve(request, this.lastAttemptIdempotencyKey).subscribe({
      next: result => {
        this.reservation = result;
        this.lookupForm.setValue({ reservationCode: result.reservationCode, customerId: result.customerId });
        this.notice = 'Reservation created successfully.';
        this.lastAttemptFingerprint = '';
        this.lastAttemptIdempotencyKey = '';
        this.reserveForm.reset({ customerId: '', promoCode: '', cartReference: '', cartAmount: 1000, currency: 'INR' });
        this.loading = false;
      },
      error: error => { this.error = this.errorMessage(error); this.loading = false; }
    });
  }

  lookup(): void {
    if (this.lookupForm.invalid) { this.lookupForm.markAllAsTouched(); return; }
    const raw = this.lookupForm.getRawValue();
    this.loading = true;
    this.error = '';
    this.api.getReservation(raw.reservationCode.trim(), raw.customerId.trim()).subscribe({
      next: result => { this.reservation = result; this.loading = false; },
      error: error => { this.error = this.errorMessage(error); this.loading = false; this.reservation = null; }
    });
  }

  private createIdempotencyKey(): string {
    return typeof crypto !== 'undefined' && 'randomUUID' in crypto
      ? crypto.randomUUID()
      : `fc-${Date.now()}-${Math.random().toString(16).slice(2)}`;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: string } | null;
      return body?.message ?? `Request failed (HTTP ${error.status}). Check backend logs for details.`;
    }
    return 'An unexpected error occurred.';
  }
}
