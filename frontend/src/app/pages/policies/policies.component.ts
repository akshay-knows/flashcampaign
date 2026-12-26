import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { RedemptionPolicy } from '../../core/models/api.models';
import { CatalogApiService } from '../../core/services/catalog-api.service';

@Component({
  selector: 'fc-policies',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './policies.component.html'
})
export class PoliciesComponent {
  private readonly api = inject(CatalogApiService);
  private readonly fb = inject(FormBuilder);
  campaignCode = '';
  policy: RedemptionPolicy | null = null;
  loading = false;
  saving = false;
  error = '';
  notice = '';

  get hasInvalidLimits(): boolean {
    const limits = this.form.getRawValue();
    return limits.maxPerCustomer > limits.maxRedemptions;
  }

  form = this.fb.nonNullable.group({
    maxRedemptions: [1000, [Validators.required, Validators.min(1)]],
    maxPerCustomer: [5, [Validators.required, Validators.min(1)]]
  });

  loadPolicy(): void {
    if (!this.campaignCode.trim()) { this.error = 'Enter a campaign code first.'; return; }
    this.loading = true;
    this.error = '';
    this.notice = '';
    this.policy = null;
    this.api.getPolicy(this.campaignCode.trim()).subscribe({
      next: policy => {
        this.policy = policy;
        this.form.setValue({ maxRedemptions: policy.maxRedemptions, maxPerCustomer: policy.maxPerCustomer });
        this.loading = false;
      },
      error: (error: unknown) => {
        this.loading = false;
        if (error instanceof HttpErrorResponse && error.status === 404) {
          this.form.reset({ maxRedemptions: 1000, maxPerCustomer: 5 });
          this.notice = 'No policy exists for this campaign yet. You can create one.';
        } else {
          this.error = this.errorMessage(error);
        }
      }
    });
  }

  savePolicy(): void {
    if (this.form.invalid || !this.campaignCode.trim()) { this.form.markAllAsTouched(); return; }
    // Mirror the backend's cross-field rule before sending the policy mutation.
    // Keep the same cross-field quota rule as the redemption service.
    if (this.hasInvalidLimits) {
      this.error = 'Maximum per customer cannot exceed maximum total redemptions.';
      return;
    }

    const request = this.form.getRawValue();
    const isUpdate = this.policy !== null;
    this.saving = true;
    this.error = '';
    const operation = isUpdate
      ? this.api.updatePolicy(this.campaignCode.trim(), request)
      : this.api.createPolicy(this.campaignCode.trim(), request);
    operation.subscribe({
      next: policy => {
        this.policy = policy;
        this.notice = isUpdate ? 'Redemption policy updated.' : 'Redemption policy created.';
        this.saving = false;
      },
      error: error => { this.error = this.errorMessage(error); this.saving = false; }
    });
  }

  toggleStatus(): void {
    if (!this.policy || this.saving || this.loading) return;

    const nextStatus = this.policy.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE';
    this.saving = true;
    this.error = '';
    this.api.updatePolicyStatus(this.campaignCode.trim(), nextStatus).subscribe({
      next: policy => {
        this.policy = policy;
        this.notice = `Policy status changed to ${policy.status}.`;
        this.saving = false;
      },
      error: error => {
        this.error = this.errorMessage(error);
        this.saving = false;
      }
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
