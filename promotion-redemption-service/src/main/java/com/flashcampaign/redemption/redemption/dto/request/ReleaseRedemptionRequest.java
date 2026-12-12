package com.flashcampaign.redemption.redemption.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReleaseRedemptionRequest {

    @NotBlank(message = "Release reason is required")
    @Size(max = 255)
    private String reason;

    /*
     * POST /api/v1/internal/redemptions/{reservationCode}/release
     *
     * Sample request:
     * {
     *   "reason": "ORDER_PAYMENT_FAILED"
     * }
     */
}
