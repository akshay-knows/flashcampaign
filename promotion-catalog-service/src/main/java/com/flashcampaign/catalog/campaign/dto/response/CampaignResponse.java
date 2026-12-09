package com.flashcampaign.catalog.campaign.dto.response;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import lombok.Builder;
import lombok.Data;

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

    private Integer maxEntries;

    private Integer maxEntriesPerCustomer;

    private CampaignStatus status;

    private Long version;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}