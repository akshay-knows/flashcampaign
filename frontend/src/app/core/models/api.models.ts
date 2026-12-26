export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  first: boolean;
  last: boolean;
}
export interface Campaign {
  id: number; campaignCode: string; campaignName: string; promoCode: string; description?: string;
  startAt: string; endAt: string; status: 'DRAFT'|'ACTIVE'|'INACTIVE'|'EXPIRED'; version: number;
  offerId: number; offerCode: string; offerName: string; offerVersionNumber: number;
  offerType: 'FLAT'|'PERCENTAGE'; discountValue: number; currency: string;
  minimumCartValue: number; maximumDiscountAmount?: number; createdAt: string; updatedAt: string;
}
export interface CreateCampaignRequest {
  campaignCode: string; campaignName: string; promoCode: string; description: string;
  startAt: string; endAt: string; offerId: number; offerVersionNumber: number;
}
export interface Offer {
  id: number; offerCode: string; offerName: string; description?: string;
  status: 'DRAFT'|'ACTIVE'|'INACTIVE'; latestVersionNumber: number; createdAt: string; updatedAt: string;
}
export interface OfferTerms {
  offerType: 'FLAT'|'PERCENTAGE'; discountValue: number; currency: string;
  minimumCartValue: number; maximumDiscountAmount?: number;
}
export interface CreateOfferRequest {
  offerCode: string; offerName: string; description: string; initialVersion: OfferTerms;
}
export interface OfferVersion extends OfferTerms {
  id: number; offerId: number; offerCode: string; versionNumber: number; createdAt: string;
}
export interface UpdateCampaignRequest {
  version: number; campaignName: string; promoCode: string; description: string;
  startAt: string; endAt: string; offerId: number; offerVersionNumber: number;
}
export interface CloneCampaignRequest {
  campaignCode: string; campaignName: string; promoCode: string; description: string;
  startAt: string; endAt: string;
}
export interface RedemptionPolicy {
  id: number; campaignCode: string; maxRedemptions: number; maxPerCustomer: number;
  reservedCount: number; confirmedCount: number; availableRedemptions: number;
  status: 'ACTIVE'|'INACTIVE'; createdAt: string; updatedAt: string;
}
export interface Redemption {
  id: number; reservationCode: string; customerId: string; campaignCode: string; promoCode: string;
  cartReference: string; orderReference?: string; cartAmount: number; discountAmount: number;
  payableAmount: number; currency: string; offerVersionNumber: number;
  status: 'RESERVED'|'CONFIRMED'|'RELEASED'|'EXPIRED'; expiresAt: string;
  confirmedAt?: string; releasedAt?: string; expiredAt?: string; createdAt: string;
}
export interface CreateRedemptionRequest {
  customerId: string; promoCode: string; cartReference: string; cartAmount: number; currency: string;
}
