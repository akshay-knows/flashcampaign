package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DiscountCalculationServiceTest {

    private final DiscountCalculationService calculator = new DiscountCalculationService();

    @Test
    void calculateDiscountReturnsTwentyPercentForEligibleInrCart() {
        // TEST TYPE: PRIMARY METHOD TEST - percentage calculation
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setPromoCode("SAVE20");
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("20"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("500"));
        promotion.setMaximumDiscountAmount(null);

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("2000.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("400.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no repository or service collaborators.
    }

    @Test
    void calculateDiscountReturnsFlatAmountForEligibleCart() {
        // TEST TYPE: PRIMARY METHOD TEST - flat discount calculation
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(new BigDecimal("150"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("500"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("1000.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("150.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountAppliesMaximumDiscountCap() {
        // TEST TYPE: BUSINESS-RULE TEST - maximum discount cap
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("50"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("100"));
        promotion.setMaximumDiscountAmount(new BigDecimal("300"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("1000.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("300.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountDoesNotApplyCapWhenCalculatedDiscountIsBelowCap() {
        // TEST TYPE: EDGE-CASE TEST - cap exists but does not constrain the discount
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("10"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("100"));
        promotion.setMaximumDiscountAmount(new BigDecimal("500"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("1000.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("100.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountNeverExceedsCartAmountForFlatOffer() {
        // TEST TYPE: EDGE-CASE TEST - flat discount exceeds cart total
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(new BigDecimal("1000"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("100"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("200.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("200.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountRoundsPercentageToCurrencyMinorUnit() {
        // TEST TYPE: EDGE-CASE TEST - monetary rounding
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("10"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("1"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("10.05"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("1.01"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountSupportsCurrencyWithZeroFractionDigits() {
        // TEST TYPE: EDGE-CASE TEST - currency precision differs from INR
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("10"));
        promotion.setCurrency("JPY");
        promotion.setMinimumCartValue(new BigDecimal("1"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("1000"), "JPY");

        // ASSERT
        assertEquals(new BigDecimal("100"), result);
        assertEquals(0, result.scale());
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountAllowsExactlyOneHundredPercent() {
        // TEST TYPE: EDGE-CASE TEST - percentage upper boundary
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("100"));
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("1"));

        // ACT
        BigDecimal result = calculator.calculateDiscount(
                promotion, new BigDecimal("250.00"), "INR");

        // ASSERT
        assertEquals(new BigDecimal("250.00"), result);
        // VERIFY
        // The calculator is a pure unit; it has no collaborators to verify.
    }

    @Test
    void calculateDiscountRejectsNullPromotion() {
        // TEST TYPE: NEGATIVE TEST - missing promotion
        // ARRANGE
        BigDecimal cartAmount = new BigDecimal("100.00");

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(null, cartAmount, "INR"));
        // VERIFY
        // No collaborators exist; exception assertion verifies the rejection.
    }

    @Test
    void calculateDiscountRejectsNullCartAmountAndNullCartCurrency() {
        // TEST TYPE: NEGATIVE TEST - missing required inputs
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCurrency("INR");

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, null, "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, new BigDecimal("100"), null))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsZeroAndNegativeCartAmount() {
        // TEST TYPE: NEGATIVE / BOUNDARY TEST - cart amount must be positive
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCurrency("INR");

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, BigDecimal.ZERO, "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, new BigDecimal("-1"), "INR"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsCurrencyMismatchAndInvalidCurrencyCode() {
        // TEST TYPE: NEGATIVE TEST - currency validation
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, new BigDecimal("100"), "USD")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(promotion, new BigDecimal("100"), "ABC"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsCartAmountWithExcessCurrencyPrecision() {
        // TEST TYPE: NEGATIVE / EDGE TEST - currency scale constraint
        // ARRANGE
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("10.001"), "INR"));
        // VERIFY
        // No collaborators exist; exception assertion verifies the rejection.
    }

    @Test
    void calculateDiscountRejectsCartBelowMinimumValueAndMissingMinimum() {
        // TEST TYPE: NEGATIVE TEST - minimum purchase rule
        // ARRANGE
        PromotionDetailsResponse belowMinimum = new PromotionDetailsResponse();
        belowMinimum.setCurrency("INR");
        belowMinimum.setMinimumCartValue(new BigDecimal("1000"));
        PromotionDetailsResponse missingMinimum = new PromotionDetailsResponse();
        missingMinimum.setCurrency("INR");

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(belowMinimum, new BigDecimal("999.99"), "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(missingMinimum, new BigDecimal("1000"), "INR"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsNullZeroAndNegativeDiscountTerms() {
        // TEST TYPE: NEGATIVE TEST - invalid discount terms
        // ARRANGE
        PromotionDetailsResponse missing = new PromotionDetailsResponse();
        missing.setOfferType(OfferType.FLAT);
        missing.setCurrency("INR");
        missing.setMinimumCartValue(BigDecimal.ONE);
        PromotionDetailsResponse zero = new PromotionDetailsResponse();
        zero.setOfferType(OfferType.FLAT);
        zero.setDiscountValue(BigDecimal.ZERO);
        zero.setCurrency("INR");
        zero.setMinimumCartValue(BigDecimal.ONE);
        PromotionDetailsResponse negative = new PromotionDetailsResponse();
        negative.setOfferType(OfferType.FLAT);
        negative.setDiscountValue(new BigDecimal("-1"));
        negative.setCurrency("INR");
        negative.setMinimumCartValue(BigDecimal.ONE);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(missing, new BigDecimal("100"), "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(zero, new BigDecimal("100"), "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(negative, new BigDecimal("100"), "INR"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsPercentageAboveOneHundredAndMissingOfferType() {
        // TEST TYPE: NEGATIVE TEST - unsupported discount configuration
        // ARRANGE
        PromotionDetailsResponse overOneHundred = new PromotionDetailsResponse();
        overOneHundred.setOfferType(OfferType.PERCENTAGE);
        overOneHundred.setDiscountValue(new BigDecimal("100.01"));
        overOneHundred.setCurrency("INR");
        overOneHundred.setMinimumCartValue(BigDecimal.ONE);
        PromotionDetailsResponse missingType = new PromotionDetailsResponse();
        missingType.setDiscountValue(BigDecimal.ONE);
        missingType.setCurrency("INR");
        missingType.setMinimumCartValue(BigDecimal.ONE);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(overOneHundred, new BigDecimal("100"), "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(missingType, new BigDecimal("100"), "INR"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }

    @Test
    void calculateDiscountRejectsMissingOrInvalidPromotionCurrency() {
        // TEST TYPE: NEGATIVE TEST - invalid promotion currency data
        // ARRANGE
        PromotionDetailsResponse missingCurrency = new PromotionDetailsResponse();
        missingCurrency.setMinimumCartValue(BigDecimal.ONE);
        PromotionDetailsResponse invalidCurrency = new PromotionDetailsResponse();
        invalidCurrency.setCurrency("INVALID");
        invalidCurrency.setMinimumCartValue(BigDecimal.ONE);

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(missingCurrency, new BigDecimal("100"), "INR")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> calculator.calculateDiscount(invalidCurrency, new BigDecimal("100"), "INR"))
        );
        // VERIFY
        // No collaborators exist; exception assertions verify the rejections.
    }
}