package com.flashcampaign.catalog.campaign.dto.response;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class CampaignResponse {

    private Long id;
    private String campaignCode;
    private String campaignName;
    private String promoCode;
    private String description;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private CampaignStatus status;
    private Long version;

    private Long offerId;
    private String offerCode;
    private String offerName;
    private Long offerVersionNumber;
    private OfferType offerType;
    private BigDecimal discountValue;
    private String currency;
    private BigDecimal minimumCartValue;
    private BigDecimal maximumDiscountAmount;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
