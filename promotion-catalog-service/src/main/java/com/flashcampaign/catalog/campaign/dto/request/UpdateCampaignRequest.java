package com.flashcampaign.catalog.campaign.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class UpdateCampaignRequest {

    @NotNull(message = "Campaign version is required for optimistic locking")
    @PositiveOrZero(message = "Campaign version cannot be negative")
    private Long version;

    @NotBlank(message = "Campaign name is required")
    @Size(max = 150, message = "Campaign name cannot exceed 150 characters")
    private String campaignName;

    @NotBlank(message = "Promo code is required")
    @Size(max = 50, message = "Promo code cannot exceed 50 characters")
    private String promoCode;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotNull(message = "Campaign start date is required")
    private LocalDateTime startAt;

    @NotNull(message = "Campaign end date is required")
    private LocalDateTime endAt;

    @NotNull(message = "Offer ID is required")
    @Positive(message = "Offer ID must be greater than zero")
    private Long offerId;

    @NotNull(message = "Offer version number is required")
    @Positive(message = "Offer version number must be greater than zero")
    private Long offerVersionNumber;
}
