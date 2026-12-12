package com.flashcampaign.redemption.policy.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdateCampaignRedemptionPolicyRequest {

    @NotNull(message = "Maximum redemptions is required")
    @Positive(message = "Maximum redemptions must be greater than zero")
    private Integer maxRedemptions;

    @NotNull(message = "Maximum per customer is required")
    @Positive(message = "Maximum per customer must be greater than zero")
    private Integer maxPerCustomer;

    /*
     * Sample request:
     *
     * PATCH /api/v1/admin/campaigns/CMP-SUMMER-001/redemption-policy
     *
     * {
     *   "maxRedemptions": 2000,
     *   "maxPerCustomer": 3
     * }
     */
}