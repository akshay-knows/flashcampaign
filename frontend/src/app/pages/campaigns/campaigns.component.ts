import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Campaign, CloneCampaignRequest, CreateCampaignRequest, Offer, UpdateCampaignRequest } from '../../core/models/api.models';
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
  offers: Offer[] = [];
  loading = false;
  saving = false;
  showForm = false;
  searchText = '';
  statusFilter = 'ALL';
  error = '';
  notice = '';
  mode: 'create' | 'edit' | 'clone' = 'create';
  selectedCampaign: Campaign | null = null;

  form = this.fb.nonNullable.group({
    campaignCode: ['', [Validators.required, Validators.maxLength(50)]],
    campaignName: ['', [Validators.required, Validators.maxLength(150)]],
    promoCode: ['', [Validators.required, Validators.maxLength(50)]],
    description: ['', Validators.maxLength(500)],
    startAt: ['', Validators.required],
    endAt: ['', Validators.required],
    offerId: [0, [Validators.required, Validators.min(1)]],
    offerVersionNumber: [1, [Validators.required, Validators.min(1)]]
  });

  /**
   * Campaign creation and updates can only reference active offers.
   * The API still validates the selected offer because status may change after loading.
   */
  get eligibleOffers(): Offer[] {
    return this.offers.filter(offer => offer.status === 'ACTIVE');
  }

  ngOnInit(): void {
    this.loadCampaigns();
    this.api.getOffers().subscribe({ next: offers => this.offers = offers, error: err => this.error = this.errorMessage(err) });
  }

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
    this.saving = true;
    this.error = '';
    const dates = { startAt: this.toLocalDateTime(raw.startAt), endAt: this.toLocalDateTime(raw.endAt) };
    const operation = this.mode === 'edit' && this.selectedCampaign
      ? this.api.updateCampaign(this.selectedCampaign.campaignCode, {
          version: this.selectedCampaign.version, campaignName: raw.campaignName.trim(), promoCode: raw.promoCode.trim(), description: raw.description.trim(), ...dates, offerId: Number(raw.offerId), offerVersionNumber: Number(raw.offerVersionNumber)
        } satisfies UpdateCampaignRequest)
      // The clone endpoint retains the source campaign's exact immutable OfferVersion.
      // The clone form therefore keeps offer selection disabled in this mode.
      : this.mode === 'clone' && this.selectedCampaign
        ? this.api.cloneCampaign(this.selectedCampaign.campaignCode, {
            campaignCode: raw.campaignCode.trim(), campaignName: raw.campaignName.trim(), promoCode: raw.promoCode.trim(), description: raw.description.trim(), ...dates
          } satisfies CloneCampaignRequest)
        : this.api.createCampaign({ ...raw, ...dates, campaignCode: raw.campaignCode.trim(), campaignName: raw.campaignName.trim(), promoCode: raw.promoCode.trim(), description: raw.description.trim(), offerId: Number(raw.offerId), offerVersionNumber: Number(raw.offerVersionNumber) } satisfies CreateCampaignRequest);
    operation.subscribe({
      next: saved => {
        this.notice = `${saved.campaignName} saved as ${saved.status}.`;
        this.showForm = false;
        this.resetForm();
        this.saving = false;
        this.loadCampaigns();
      },
      error: err => { this.error = this.errorMessage(err); this.saving = false; }
    });
  }

  editCampaign(campaign: Campaign): void {
    if (campaign.status !== 'DRAFT') { this.error = 'Only draft campaigns can be edited.'; return; }
    this.selectedCampaign = campaign;
    this.mode = 'edit';
    this.showForm = true;
    this.form.setValue({ campaignCode: campaign.campaignCode, campaignName: campaign.campaignName, promoCode: campaign.promoCode, description: campaign.description ?? '', startAt: this.toDateTimeInput(campaign.startAt), endAt: this.toDateTimeInput(campaign.endAt), offerId: campaign.offerId, offerVersionNumber: campaign.offerVersionNumber });
  }

  cloneCampaign(campaign: Campaign): void {
    this.selectedCampaign = campaign;
    this.mode = 'clone';
    this.showForm = true;
    this.form.setValue({ campaignCode: '', campaignName: `${campaign.campaignName} copy`, promoCode: '', description: campaign.description ?? '', startAt: this.toDateTimeInput(campaign.startAt), endAt: this.toDateTimeInput(campaign.endAt), offerId: campaign.offerId, offerVersionNumber: campaign.offerVersionNumber });
  }

  onOfferSelected(): void {
    const offer = this.offers.find(item => item.id === Number(this.form.controls.offerId.value));
    if (offer) this.form.controls.offerVersionNumber.setValue(offer.latestVersionNumber);
  }

  cancelForm(): void { this.showForm = false; this.resetForm(); }

  private resetForm(): void {
    this.mode = 'create';
    this.selectedCampaign = null;
    this.form.reset({ campaignCode: '', campaignName: '', promoCode: '', description: '', startAt: '', endAt: '', offerId: 0, offerVersionNumber: 1 });
  }

  private toDateTimeInput(value: string): string { return value.slice(0, 16); }

  toggleCampaign(campaign: Campaign): void {
    // Ignore repeated lifecycle clicks while another campaign mutation is in flight.
    if (this.saving || this.loading) return;

    const action = campaign.status === 'ACTIVE'
      ? this.api.deactivateCampaign(campaign.campaignCode)
      : this.api.activateCampaign(campaign.campaignCode);
    this.error = '';
    this.saving = true;
    action.subscribe({
      next: saved => { this.notice = `Campaign ${saved.campaignCode} is ${saved.status.toLowerCase()}.`; this.saving = false; this.loadCampaigns(); },
      error: err => { this.error = this.errorMessage(err); this.saving = false; }
    });
  }

  private toLocalDateTime(value: string): string {
    return value.length === 16 ? `${value}:00` : value;
  }

  private errorMessage(error: unknown): string {
    if (error instanceof HttpErrorResponse) {
      const body = error.error as { message?: string } | null;
      return body?.message ?? (typeof error.error === 'string' ? error.error : `Request failed (HTTP ${error.status}). Check the backend logs for details.`);
    }
    return 'An unexpected error occurred.';
  }
}
