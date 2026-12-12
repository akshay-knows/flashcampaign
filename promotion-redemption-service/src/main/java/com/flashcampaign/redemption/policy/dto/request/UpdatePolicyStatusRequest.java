package com.flashcampaign.redemption.policy.dto.request;


import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class UpdatePolicyStatusRequest {

    @NotNull(message = "Policy status is required")
    private PolicyStatus status;

    /*
     * Sample request payload:
     *
     * PATCH /api/v1/admin/campaigns/CMP-SUMMER-001/redemption-policy/status
     *
     * {
     *   "status": "INACTIVE"
     * }
     */
}