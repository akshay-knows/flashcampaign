
package com.flashcampaign.catalog.campaign.dto.response;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CampaignSubmissionRulesResponse {

    private Long campaignId;

    private String campaignCode;

    private String promoCode;

    private CampaignStatus status;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Integer maxEntries;

    private Integer maxEntriesPerCustomer;

}
