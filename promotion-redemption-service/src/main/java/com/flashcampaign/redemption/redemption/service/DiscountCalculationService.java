package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Currency;
import java.util.Locale;

@Slf4j
@Service
public class DiscountCalculationService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    /*
     * Calculates discount from the immutable terms returned by Catalog Service.
     *
     * Example:
     * Cart = INR 2,000; offer = 20%; cap = INR 500; result = INR 400.
     */
    public BigDecimal calculateDiscount(
            PromotionDetailsResponse promotion,
            BigDecimal cartAmount,
            String cartCurrency) {

        log.info("Starting discount calculation. promoCode={}, cartAmount={}, currency={}",
                promotion != null ? promotion.getPromoCode() : null, cartAmount, cartCurrency);

        if (promotion == null || cartAmount == null || cartCurrency == null) {
            throw new PromotionEligibilityException(
                    "Promotion details, cart amount and currency are required.");
        }
        if (cartAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PromotionEligibilityException("Cart amount must be greater than zero.");
        }

        int currencyScale = validateCurrency(promotion.getCurrency(), cartCurrency);
        BigDecimal normalizedCartAmount;

        try {
            // Money supplied by the cart must respect the currency's minor-unit precision.
            normalizedCartAmount = cartAmount.setScale(currencyScale, RoundingMode.UNNECESSARY);
        } catch (ArithmeticException exception) {
            throw new PromotionEligibilityException(
                    "Cart amount has more decimal places than the currency supports.");
        }

        BigDecimal minimumCartValue = promotion.getMinimumCartValue();
        if (minimumCartValue == null || normalizedCartAmount.compareTo(minimumCartValue) < 0) {
            log.warn("Cart does not meet minimum promotion value. cartAmount={}, minimumCartValue={}",
                    normalizedCartAmount, minimumCartValue);
            throw new PromotionEligibilityException(
                    "Cart amount does not meet the minimum purchase requirement.");
        }

        BigDecimal discountValue = promotion.getDiscountValue();
        if (discountValue == null || discountValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new PromotionEligibilityException("Promotion contains invalid discount terms.");
        }

        BigDecimal discountAmount;
        if (promotion.getOfferType() == OfferType.FLAT) {
            log.debug("Calculating flat discount. flatAmount={}", discountValue);
            discountAmount = discountValue;
        } else if (promotion.getOfferType() == OfferType.PERCENTAGE) {
            if (discountValue.compareTo(HUNDRED) > 0) {
                throw new PromotionEligibilityException(
                        "Percentage discount cannot exceed 100%.");
            }

            log.debug("Calculating percentage discount. percentage={}", discountValue);
            discountAmount = normalizedCartAmount
                    .multiply(discountValue)
                    .divide(HUNDRED, currencyScale + 8, RoundingMode.HALF_UP);
        } else {
            throw new PromotionEligibilityException("Unsupported promotion offer type.");
        }

        BigDecimal maximumDiscount = promotion.getMaximumDiscountAmount();
        if (maximumDiscount != null && discountAmount.compareTo(maximumDiscount) > 0) {
            log.debug("Applying maximum discount cap. calculated={}, maximum={}",
                    discountAmount, maximumDiscount);
            discountAmount = maximumDiscount;
        }

        if (discountAmount.compareTo(normalizedCartAmount) > 0) {
            discountAmount = normalizedCartAmount;
        }

        discountAmount = discountAmount.setScale(currencyScale, RoundingMode.HALF_UP);
        if (discountAmount.compareTo(normalizedCartAmount) > 0) {
            // Defensive guard after rounding.
            discountAmount = normalizedCartAmount;
        }

        log.info("Discount calculated. promoCode={}, discountAmount={}, payableAmount={}",
                promotion.getPromoCode(), discountAmount,
                normalizedCartAmount.subtract(discountAmount));
        return discountAmount;
    }

    private int validateCurrency(String promotionCurrency, String cartCurrency) {
        if (promotionCurrency == null || cartCurrency == null) {
            throw new PromotionEligibilityException("Currency information is required.");
        }

        try {
            Currency offerCurrency = Currency.getInstance(promotionCurrency.trim().toUpperCase(Locale.ROOT));
            Currency requestedCurrency = Currency.getInstance(cartCurrency.trim().toUpperCase(Locale.ROOT));

            if (!offerCurrency.equals(requestedCurrency)) {
                throw new PromotionEligibilityException(
                        "Cart currency does not match promotion currency.");
            }

            int fractionDigits = requestedCurrency.getDefaultFractionDigits();
            if (fractionDigits < 0) {
                throw new PromotionEligibilityException("Unsupported currency precision.");
            }
            return fractionDigits;
        } catch (IllegalArgumentException exception) {
            throw new PromotionEligibilityException("Invalid currency code.");
        }
    }
}
