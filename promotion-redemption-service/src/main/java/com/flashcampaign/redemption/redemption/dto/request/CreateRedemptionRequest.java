package com.flashcampaign.redemption.redemption.dto.request;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class CreateRedemptionRequest {

    @NotBlank(message = "Customer ID is required")
    @Size(max = 100)
    private String customerId;

    @NotBlank(message = "Promo code is required")
    @Size(max = 50)
    private String promoCode;

    @NotBlank(message = "Cart reference is required")
    @Size(max = 100)
    private String cartReference;

    @NotNull(message = "Cart amount is required")
    @DecimalMin(value = "0.01", message = "Cart amount must be greater than zero")
    @Digits(integer = 15, fraction = 4)
    private BigDecimal cartAmount;

    @NotBlank(message = "Currency is required")
    @Pattern(
            regexp = "^[A-Z]{3}$",
            message = "Currency must be a 3-letter uppercase code"
    )
    private String currency;

    /*
     * Sample request:
     *
     * POST /api/v1/redemptions/reservations
     *
     * Header:
     * Idempotency-Key: checkout-request-10001
     *
     * Body:
     * {
     *   "customerId": "CUST-101",
     *   "promoCode": "SUMMER20",
     *   "cartReference": "CART-1001",
     *   "cartAmount": 2000.00,
     *   "currency": "INR"
     * }
     *
     * customerId will eventually come from the authenticated JWT
     * in Version 2. For Version 1, we accept it in the request.
     */
}