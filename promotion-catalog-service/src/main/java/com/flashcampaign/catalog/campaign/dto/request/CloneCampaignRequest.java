package com.flashcampaign.catalog.campaign.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class CloneCampaignRequest {

    @NotBlank(message = "New campaign code is required")
    @Size(max = 50, message = "Campaign code cannot exceed 50 characters")
    private String campaignCode;

    @NotBlank(message = "New campaign name is required")
    @Size(max = 150, message = "Campaign name cannot exceed 150 characters")
    private String campaignName;

    @NotBlank(message = "New promo code is required")
    @Size(max = 50, message = "Promo code cannot exceed 50 characters")
    private String promoCode;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotNull(message = "Campaign start date is required")
    private LocalDateTime startAt;

    @NotNull(message = "Campaign end date is required")
    private LocalDateTime endAt;
}
