package com.flashcampaign.catalog.campaign.dto.request;

import jakarta.validation.constraints.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
public class CreateCampaignRequest {

    @NotBlank(message = "Campaign code is required")
    @Size(max = 50, message = "Campaign code cannot exceed 50 characters")
    private String campaignCode;

    @NotBlank(message = "Campaign name is required")
    @Size(max = 150, message = "Campaign name cannot exceed 150 characters")
    private String campaignName;

    @NotBlank(message = "Promo code is required")
    @Size(max = 50, message = "Promo code cannot exceed 50 characters")
    private String promoCode;

    @Size(max = 500, message = "Description cannot exceed 500 characters")
    private String description;

    @NotNull(message = "Start date is required")
    private LocalDateTime startAt;

    @NotNull(message = "End date is required")
    private LocalDateTime endAt;

    @NotNull(message = "Maximum entries is required")
    @Positive(message = "Maximum entries must be greater than zero")
    private Integer maxEntries;

    @NotNull(message = "Maximum entries per customer is required")
    @Positive(message = "Maximum entries per customer must be greater than zero")
    private Integer maxEntriesPerCustomer;
}