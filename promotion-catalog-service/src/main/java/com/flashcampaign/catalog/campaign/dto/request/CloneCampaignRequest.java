
package com.flashcampaign.catalog.campaign.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

@Getter
@Setter
@NoArgsConstructor
public class CloneCampaignRequest {

    @NotBlank(message = "Campaign code is required")
    @Size(max = 50, message = "Campaign code cannot exceed 50 characters")
    private String campaignCode;

    @NotBlank(message = "Campaign name is required")
    @Size(max = 150, message = "Campaign name cannot exceed 150 characters")
    private String campaignName;

    @NotBlank(message = "Promo code is required")
    @Size(max = 50, message = "Promo code cannot exceed 50 characters")
    private String promoCode;

}
