import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Campaign, CreateCampaignRequest } from '../../core/models/api.models';
import { CatalogApiService } from '../../core/services/catalog-api.service';

@Component({
  selector: 'fc-campaigns',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  templateUrl: './campaigns.component.html'
})
export class CampaignsComponent implements OnInit {
  private readonly api = inject(CatalogApiService);
  private readonly fb = inject(FormBuilder);
  campaigns: Campaign[] = [];
  loading = false;
  saving = false;
  showForm = false;
  searchText = '';
  statusFilter = 'ALL';
  error = '';
  notice = '';

  form = this.fb.nonNullable.group({
    campaignCode: ['', [Validators.required, Validators.maxLength(50)]],
    campaignName: ['', [Validators.required, Validators.maxLength(150)]],
    promoCode: ['', [Validators.required, Validators.maxLength(50)]],
    description: ['', Validators.maxLength(500)],
    startAt: ['', Validators.required],
    endAt: ['', Validators.required],
    offerId: [1, [Validators.required, Validators.min(1)]],
    offerVersionNumber: [1, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void { this.loadCampaigns(); }

  loadCampaigns(): void {
    this.loading = true;
    this.error = '';
    this.api.getCampaigns({ page: 0, size: 100, status: this.statusFilter, campaignName: this.searchText }).subscribe({
      next: page => { this.campaigns = page.content; this.loading = false; },
      error: err => { this.error = this.errorMessage(err); this.loading = false; }
    });
  }

  createCampaign(): void {
    if (this.form.invalid) { this.form.markAllAsTouched(); return; }
    const raw = this.form.getRawValue();
    const request: CreateCampaignRequest = {
      ...raw,
      startAt: this.toLocalDateTime(raw.startAt),
      endAt: this.toLocalDateTime(raw.endAt),
      offerId: Number(raw.offerId),
      offerVersionNumber: Number(raw.offerVersionNumber)
    };
    this.saving = true;
    this.error = '';
    this.api.createCampaign(request).subscribe({
      next: () => {
        this.notice = 'Campaign created successfully.';
        this.form.reset({ campaignCode: '', campaignName: '', promoCode: '', description: '', startAt: '', endAt: '', offerId: 1, offerVersionNumber: 1 });
        this.showForm = false;
        this.saving = false;
        this.loadCampaigns();
      },
      error: err => { this.error = this.errorMessage(err); this.saving = false; }
    });
  }

  toggleCampaign(campaign: Campaign): void {
    const action = campaign.status === 'ACTIVE'
      ? this.api.deactivateCampaign(campaign.campaignCode)
      : this.api.activateCampaign(campaign.campaignCode);
    this.error = '';
    action.subscribe({
      next: () => { this.notice = 'Campaign status updated.'; this.loadCampaigns(); },
      error: err => { this.error = this.errorMessage(err); }
    });
  }

  private toLocalDateTime(value: string): string {
    return value.length === 16 ? `${value}:00` : value;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: string } | null;
      return body?.message ?? `Request failed (HTTP ${error.status}). Check the backend logs for details.`;
    }
    return 'An unexpected error occurred.';
  }
}
