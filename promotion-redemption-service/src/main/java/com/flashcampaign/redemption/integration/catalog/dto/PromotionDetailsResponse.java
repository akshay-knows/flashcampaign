package com.flashcampaign.redemption.integration.catalog.dto;

import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class PromotionDetailsResponse {

    private Long campaignId;

    private String campaignCode;

    private String campaignName;

    private String promoCode;

    private CatalogCampaignStatus status;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Long campaignVersion;

    private Long offerId;

    private String offerCode;

    private Long offerVersionNumber;

    private OfferType offerType;

    private BigDecimal discountValue;

    private String currency;

    private BigDecimal minimumCartValue;

    private BigDecimal maximumDiscountAmount;

    /*
     * Actual response from Promotion Catalog Service:
     *
     * GET /api/v1/internal/promotions/SUMMER20
     *
     * {
     *   "campaignId": 101,
     *   "campaignCode": "SUMMER2027",
     *   "campaignName": "Summer Sale",
     *   "promoCode": "SUMMER20",
     *   "status": "ACTIVE",
     *   "startAt": "2027-01-01T00:00:00",
     *   "endAt": "2027-01-31T23:59:59",
     *   "campaignVersion": 0,
     *   "offerId": 1,
     *   "offerCode": "SUMMER-OFFER",
     *   "offerVersionNumber": 2,
     *   "offerType": "PERCENTAGE",
     *   "discountValue": 20.0000,
     *   "currency": "INR",
     *   "minimumCartValue": 1000.0000,
     *   "maximumDiscountAmount": 500.0000
     * }
     */
}