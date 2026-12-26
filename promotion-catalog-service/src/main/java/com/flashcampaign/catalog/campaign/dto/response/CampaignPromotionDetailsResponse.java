
package com.flashcampaign.catalog.campaign.dto.response;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class CampaignPromotionDetailsResponse {

    private Long campaignId;
    private String campaignCode;
    private String campaignName;
    private String promoCode;
    private CampaignStatus status;

    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Long campaignVersion;

    // Associated Offer details
    private Long offerId;
    private String offerCode;
    private Long offerVersionNumber;

    // Immutable discount terms from the pinned OfferVersion
    private OfferType offerType;
    private BigDecimal discountValue;
    private String currency;
    private BigDecimal minimumCartValue;
    private BigDecimal maximumDiscountAmount;

    /*
     * Sample response payload:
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
