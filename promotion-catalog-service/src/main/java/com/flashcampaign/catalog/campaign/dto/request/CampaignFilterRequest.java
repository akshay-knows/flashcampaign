
package com.flashcampaign.catalog.campaign.dto.request;

import com.flashcampaign.catalog.campaign.enums.CampaignStatus;

import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CampaignFilterRequest {

    private CampaignStatus status;

    @Size(max = 150, message = "Campaign name cannot exceed 150 characters")
    private String campaignName;

    private LocalDateTime startDateFrom;

    private LocalDateTime endDateUntil;

}
