package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;

@Slf4j
@Service
public class DiscountCalculationService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /*
     * Calculates the discount using the immutable offer terms
     * returned by Promotion Catalog Service.
     *
     * Sample:
     *
     * Cart Amount  = INR 2000
     * Offer Type   = PERCENTAGE
     * Discount     = 20%
     * Maximum Cap  = INR 500
     *
     * Calculated Discount = INR 400
     */
    public BigDecimal calculateDiscount(
            PromotionDetailsResponse promotion,
            BigDecimal cartAmount,
            String cartCurrency) {

        log.info(
                "Starting discount calculation. promoCode={}, cartAmount={}, currency={}",
                promotion != null ? promotion.getPromoCode() : null,
                cartAmount,
                cartCurrency
        );

        // Step 1: Validate input.
        if (promotion == null || cartAmount == null || cartCurrency == null) {

            throw new PromotionEligibilityException(
                    "Promotion details, cart amount and currency are required."
            );
        }

        if (cartAmount.compareTo(BigDecimal.ZERO) <= 0) {

            throw new PromotionEligibilityException(
                    "Cart amount must be greater than zero."
            );
        }

        // Step 2: Validate currency.
        int currencyScale = validateCurrency(
                promotion.getCurrency(),
                cartCurrency
        );

        // Step 3: Validate minimum cart value.
        BigDecimal minimumCartValue = promotion.getMinimumCartValue();

        if (minimumCartValue == null
                || cartAmount.compareTo(minimumCartValue) < 0) {

            log.warn(
                    "Cart does not meet promotion minimum value. cartAmount={}, minimumCartValue={}",
                    cartAmount,
                    minimumCartValue
            );

            throw new PromotionEligibilityException(
                    "Cart amount does not meet the minimum purchase requirement."
            );
        }

        // Step 4: Validate discount terms.
        BigDecimal discountValue = promotion.getDiscountValue();

        if (discountValue == null
                || discountValue.compareTo(BigDecimal.ZERO) <= 0) {

            throw new PromotionEligibilityException(
                    "Promotion contains invalid discount terms."
            );
        }

        // Step 5: Calculate discount based on offer type.
        BigDecimal discountAmount;

        if (promotion.getOfferType() == OfferType.FLAT) {

            log.debug("Calculating flat discount.");

            discountAmount = discountValue;

        } else if (promotion.getOfferType() == OfferType.PERCENTAGE) {

            if (discountValue.compareTo(HUNDRED) > 0) {

                throw new PromotionEligibilityException(
                        "Percentage discount cannot exceed 100%."
                );
            }

            log.debug(
                    "Calculating percentage discount. percentage={}",
                    discountValue
            );

            discountAmount = cartAmount
                    .multiply(discountValue)
                    .divide(
                            HUNDRED,
                            currencyScale + 8,
                            RoundingMode.HALF_UP
                    );

        } else {

            throw new PromotionEligibilityException(
                    "Unsupported promotion offer type."
            );
        }

        // Step 6: Apply maximum discount cap, if configured.
        BigDecimal maximumDiscount =
                promotion.getMaximumDiscountAmount();

        if (maximumDiscount != null
                && discountAmount.compareTo(maximumDiscount) > 0) {

            log.debug(
                    "Maximum discount cap applied. calculated={}, maximum={}",
                    discountAmount,
                    maximumDiscount
            );

            discountAmount = maximumDiscount;
        }

        // Step 7: Discount cannot exceed the cart amount.
        if (discountAmount.compareTo(cartAmount) > 0) {

            discountAmount = cartAmount;
        }

        // Step 8: Round based on the currency's minor unit precision.
        discountAmount = discountAmount.setScale(
                currencyScale,
                RoundingMode.HALF_UP
        );

        log.info(
                "Discount calculated successfully. promoCode={}, discountAmount={}",
                promotion.getPromoCode(),
                discountAmount
        );

        return discountAmount;
    }

    /*
     * Validates both currencies and returns the number of
     * fractional digits supported by the requested currency.
     */
    private int validateCurrency(
            String promotionCurrency,
            String cartCurrency) {

        if (promotionCurrency == null || cartCurrency == null) {

            throw new PromotionEligibilityException(
                    "Currency information is required."
            );
        }

        try {

            Currency offerCurrency =
                    Currency.getInstance(promotionCurrency.trim().toUpperCase());

            Currency requestedCurrency =
                    Currency.getInstance(cartCurrency.trim().toUpperCase());

            if (!offerCurrency.equals(requestedCurrency)) {

                throw new PromotionEligibilityException(
                        "Cart currency does not match promotion currency."
                );
            }

            int fractionDigits =
                    requestedCurrency.getDefaultFractionDigits();

            if (fractionDigits < 0) {

                throw new PromotionEligibilityException(
                        "Unsupported currency precision."
                );
            }

            return fractionDigits;

        } catch (IllegalArgumentException exception) {

            throw new PromotionEligibilityException(
                    "Invalid currency code."
            );
        }
    }
}