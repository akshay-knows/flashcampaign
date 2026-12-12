package com.flashcampaign.redemption.redemption.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ConfirmRedemptionRequest {

    @NotBlank(message = "Order reference is required")
    @Size(max = 100)
    private String orderReference;

    /*
     * POST /api/v1/internal/redemptions/{reservationCode}/confirm
     *
     * Sample request:
     * {
     *   "orderReference": "ORD-10001"
     * }
     */
}
