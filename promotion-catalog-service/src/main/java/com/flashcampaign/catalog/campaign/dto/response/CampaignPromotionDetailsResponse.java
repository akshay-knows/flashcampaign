package com.flashcampaign.catalog.campaign.dto.response;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CampaignPromotionDetailsResponse {

    private Long campaignId;
    private String campaignCode;
    private String promoCode;
    private CampaignStatus status;
    private LocalDateTime startAt;
    private LocalDateTime endAt;
    private Long campaignVersion;
    private Long offerId;
    private String offerCode;
    private Long offerVersionNumber;
}
