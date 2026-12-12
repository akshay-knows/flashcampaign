package com.flashcampaign.redemption.policy.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CreateCampaignRedemptionPolicyRequest {

    @NotNull(message = "Maximum redemptions is required")
    @Positive(message = "Maximum redemptions must be greater than zero")
    private Integer maxRedemptions;

    @NotNull(message = "Maximum redemptions per customer is required")
    @Positive(message = "Maximum per customer must be greater than zero")
    private Integer maxPerCustomer;

    /*
     * Sample request payload:
     *
     * POST /api/v1/admin/campaigns/CMP-SUMMER-001/redemption-policy
     *
     * {
     *   "maxRedemptions": 1000,
     *   "maxPerCustomer": 2
     * }
     */

}