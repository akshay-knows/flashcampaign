package com.flashcampaign.catalog.offer.dto.request;

import com.flashcampaign.catalog.offer.enums.OfferType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class OfferTermsRequest {

    @NotNull(message = "Offer type is required")
    private OfferType offerType;

    @NotNull(message = "Discount value is required")
    @DecimalMin(value = "0.01", message = "Discount value must be greater than zero")
    @Digits(integer = 10, fraction = 4)
    private BigDecimal discountValue;

    @NotBlank(message = "Currency is required")
    @Pattern(regexp = "^[A-Z]{3}$", message = "Currency must be a 3-letter uppercase code")
    private String currency;

    @NotNull(message = "Minimum cart value is required")
    @DecimalMin(value = "0.00")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal minimumCartValue;

    @DecimalMin(value = "0.01", message = "Maximum discount must be greater than zero")
    @Digits(integer = 10, fraction = 2)
    private BigDecimal maximumDiscountAmount;
}