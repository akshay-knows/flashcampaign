import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { CatalogApiService } from '../../core/services/catalog-api.service';
import { Offer, OfferTerms, OfferVersion } from '../../core/models/api.models';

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
  editingOffer: Offer | null = null;
  selectedVersion: OfferVersion | null = null;

  form = this.fb.nonNullable.group({
    offerCode: ['', [Validators.required, Validators.maxLength(50)]],
    offerName: ['', [Validators.required, Validators.maxLength(150)]],
    description: ['', Validators.maxLength(500)],
    offerType: ['PERCENTAGE' as 'FLAT'|'PERCENTAGE', Validators.required],
    discountValue: [10, [Validators.required, Validators.min(0.01)]],
    currency: ['INR', [Validators.required, Validators.pattern(/^[A-Z]{3}$/)]],
    minimumCartValue: [0, [Validators.required, Validators.min(0)]],
    maximumDiscountAmount: [500, Validators.min(0)]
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
    if (raw.offerType === 'PERCENTAGE' && Number(raw.discountValue) > 100) {
      this.error = 'Percentage discount cannot exceed 100.';
      this.form.controls.discountValue.setErrors({ maxPercentage: true });
      this.form.controls.discountValue.markAsTouched();
      return;
    }

    // Offer identity and description are immutable in the current API;
    // editing an offer creates a new version containing discount terms only.
    const terms = this.toTerms(raw);
    this.saving = true;
    this.error = '';

    if (this.editingOffer) {
      const offerId = this.editingOffer.id;
      this.api.createOfferVersion(offerId, terms).subscribe({
        next: version => {
          this.selectedVersion = version;
          this.finishSave(`Offer updated as immutable version ${version.versionNumber}.`);
        },
        error: error => this.failSave(error)
      });
      return;
    }

    this.api.createOffer({
      offerCode: raw.offerCode.trim(),
      offerName: raw.offerName.trim(),
      description: raw.description.trim(),
      initialVersion: terms
    }).subscribe({
      next: offer => {
        this.selectedVersion = null;
        this.finishSave(`Offer ${offer.offerCode} was saved with version ${offer.latestVersionNumber}.`);
        this.api.getOfferVersion(offer.id, offer.latestVersionNumber).subscribe({
          next: version => this.selectedVersion = version,
          error: error => this.error = this.errorMessage(error)
        });
      },
      error: error => this.failSave(error)
    });
  }

  editOffer(offer: Offer): void {
    this.error = '';
    this.notice = '';
    this.loading = true;
    this.api.getOfferVersion(offer.id, offer.latestVersionNumber).subscribe({
      next: version => {
        this.editingOffer = offer;
        this.selectedVersion = version;
        this.form.setValue({
          offerCode: offer.offerCode,
          offerName: offer.offerName,
          description: offer.description ?? '',
          offerType: version.offerType,
          discountValue: version.discountValue,
          currency: version.currency,
          minimumCartValue: version.minimumCartValue,
          maximumDiscountAmount: version.maximumDiscountAmount ?? 0
        });
        this.showForm = true;
        this.loading = false;
      },
      error: err => { this.error = this.errorMessage(err); this.loading = false; }
    });
  }

  viewOffer(offer: Offer): void {
    this.error = '';
    this.loading = true;
    this.api.getOfferVersion(offer.id, offer.latestVersionNumber).subscribe({
      next: version => { this.selectedVersion = version; this.loading = false; },
      error: err => { this.error = this.errorMessage(err); this.loading = false; }
    });
  }

  toggleOffer(offer: Offer): void {
    const operation = offer.status === 'ACTIVE' ? this.api.deactivateOffer(offer.id) : this.api.activateOffer(offer.id);
    this.saving = true;
    this.error = '';
    operation.subscribe({
      next: saved => { this.notice = `Offer ${saved.offerCode} is ${saved.status.toLowerCase()}.`; this.saving = false; this.loadOffers(); },
      error: err => { this.error = this.errorMessage(err); this.saving = false; }
    });
  }

  cancelForm(): void {
    this.showForm = false;
    this.resetForm();
  }

  private finishSave(message: string): void {
    this.notice = message;
    this.showForm = false;
    this.saving = false;
    this.resetForm();
    this.loadOffers();
  }

  private failSave(error: unknown): void {
    this.error = this.errorMessage(error);
    this.saving = false;
  }

  private resetForm(): void {
    this.editingOffer = null;
    this.form.reset({
      offerCode: '',
      offerName: '',
      description: '',
      offerType: 'PERCENTAGE',
      discountValue: 10,
      currency: 'INR',
      minimumCartValue: 0,
      maximumDiscountAmount: 500
    });
  }

  private toTerms(raw: { offerType: 'FLAT' | 'PERCENTAGE'; discountValue: number; currency: string; minimumCartValue: number; maximumDiscountAmount: number }): OfferTerms {
    return {
      offerType: raw.offerType,
      discountValue: Number(raw.discountValue),
      currency: raw.currency.trim().toUpperCase(),
      minimumCartValue: Number(raw.minimumCartValue),
      ...(Number(raw.maximumDiscountAmount) > 0 ? { maximumDiscountAmount: Number(raw.maximumDiscountAmount) } : {})
    };
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: string } | null;
      return body?.message ?? (typeof error.error === 'string' ? error.error : `Request failed (HTTP ${error.status}). Check backend logs for details.`);
    }
    return 'An unexpected error occurred.';
  }
}
