import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CatalogApiService } from '../../core/services/catalog-api.service';
import { Offer, CreateOfferRequest } from '../../core/models/api.models';

@Component({
  selector: 'fc-offers',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './offers.component.html'
})
export class OffersComponent implements OnInit {
  private readonly api = inject(CatalogApiService);
  private readonly fb = inject(FormBuilder);
  offers: Offer[] = [];
  loading = false;
  saving = false;
  showForm = false;
  error = '';
  notice = '';

  form = this.fb.nonNullable.group({
    offerCode: ['', [Validators.required, Validators.maxLength(50)]],
    offerName: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', Validators.maxLength(500)],
    offerType: ['PERCENTAGE' as 'FLAT'|'PERCENTAGE', Validators.required],
    discountValue: [10, [Validators.required, Validators.min(0.01)]],
    currency: ['INR', [Validators.required, Validators.pattern(/^[A-Z]{3}$/)]],
    minimumCartValue: [0, [Validators.required, Validators.min(0)]],
    maximumDiscountAmount: [500, Validators.min(0.01)]
  });

  ngOnInit(): void { this.loadOffers(); }

  loadOffers(): void {
    this.loading = true;
    this.error = '';
    this.api.getOffers().subscribe({
      next: offers => { this.offers = offers; this.loading = false; },
      error: err => { this.error = this.errorMessage(err); this.loading = false; }
    });
  }

  createOffer(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const raw = this.form.getRawValue();
    const request: CreateOfferRequest = {
      offerCode: raw.offerCode.trim(),
      offerName: raw.offerName.trim(),
      description: raw.description.trim(),
      initialVersion: {
        offerType: raw.offerType,
        discountValue: Number(raw.discountValue),
        currency: raw.currency.toUpperCase(),
        minimumCartValue: Number(raw.minimumCartValue),
        ...(raw.maximumDiscountAmount ? { maximumDiscountAmount: Number(raw.maximumDiscountAmount) } : {})
      }
    };
    this.saving = true;
    this.error = '';
    this.api.createOffer(request).subscribe({
      next: () => {
        this.notice = 'Offer created. The first immutable version is ready to associate with a campaign.';
        this.showForm = false;
        this.saving = false;
        this.loadOffers();
      },
      error: err => { this.error = this.errorMessage(err); this.saving = false; }
    });
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: string } | null;
      return body?.message ?? `Request failed (HTTP ${error.status}). Check backend logs for details.`;
    }
    return 'An unexpected error occurred.';
  }
}
