import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { Campaign, CloneCampaignRequest, CreateCampaignRequest, CreateOfferRequest, Offer, OfferTerms, OfferVersion, PageResponse, RedemptionPolicy, UpdateCampaignRequest } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class CatalogApiService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = environment.apiBaseUrl;

  getCampaigns(filters: { page?: number; size?: number; status?: string; campaignName?: string } = {}): Observable<PageResponse<Campaign>> {
    let params = new HttpParams().set('page', filters.page ?? 0).set('size', filters.size ?? 20).set('sort', 'createdAt,desc');
    if (filters.status && filters.status !== 'ALL') params = params.set('status', filters.status);
    if (filters.campaignName?.trim()) params = params.set('campaignName', filters.campaignName.trim());
    return this.http.get<PageResponse<Campaign>>(`${this.baseUrl}/admin/campaigns`, { params });
  }

  createCampaign(request: CreateCampaignRequest): Observable<Campaign> {
    return this.http.post<Campaign>(`${this.baseUrl}/admin/campaigns`, request);
  }

  getCampaign(code: string): Observable<Campaign> {
    return this.http.get<Campaign>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}`);
  }

  updateCampaign(code: string, request: UpdateCampaignRequest): Observable<Campaign> {
    return this.http.put<Campaign>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}`, request);
  }

  cloneCampaign(code: string, request: CloneCampaignRequest): Observable<Campaign> {
    return this.http.post<Campaign>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/clone`, request);
  }

  activateCampaign(code: string): Observable<Campaign> {
    return this.http.post<Campaign>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/activate`, {});
  }

  deactivateCampaign(code: string): Observable<Campaign> {
    return this.http.post<Campaign>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/deactivate`, {});
  }

  getOffers(): Observable<Offer[]> {
    return this.http.get<Offer[]>(`${this.baseUrl}/admin/offers`);
  }

  createOffer(request: CreateOfferRequest): Observable<Offer> {
    return this.http.post<Offer>(`${this.baseUrl}/admin/offers`, request);
  }

  getOfferVersion(offerId: number, versionNumber: number): Observable<OfferVersion> {
    return this.http.get<OfferVersion>(`${this.baseUrl}/admin/offers/${offerId}/versions/${versionNumber}`);
  }

  createOfferVersion(offerId: number, terms: OfferTerms): Observable<OfferVersion> {
    return this.http.post<OfferVersion>(`${this.baseUrl}/admin/offers/${offerId}/versions`, terms);
  }

  activateOffer(offerId: number): Observable<Offer> {
    return this.http.post<Offer>(`${this.baseUrl}/admin/offers/${offerId}/activate`, {});
  }

  deactivateOffer(offerId: number): Observable<Offer> {
    return this.http.post<Offer>(`${this.baseUrl}/admin/offers/${offerId}/deactivate`, {});
  }

  getPolicy(code: string): Observable<RedemptionPolicy> {
    return this.http.get<RedemptionPolicy>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/redemption-policy`);
  }

  createPolicy(code: string, request: { maxRedemptions: number; maxPerCustomer: number }): Observable<RedemptionPolicy> {
    return this.http.post<RedemptionPolicy>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/redemption-policy`, request);
  }

  updatePolicy(code: string, request: { maxRedemptions: number; maxPerCustomer: number }): Observable<RedemptionPolicy> {
    return this.http.patch<RedemptionPolicy>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/redemption-policy`, request);
  }

  updatePolicyStatus(code: string, status: 'ACTIVE'|'INACTIVE'): Observable<RedemptionPolicy> {
    return this.http.patch<RedemptionPolicy>(`${this.baseUrl}/admin/campaigns/${encodeURIComponent(code)}/redemption-policy/status`, { status });
  }
}
