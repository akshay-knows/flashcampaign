package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignStatus;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class DiscountCalculationServiceTest {

    private final DiscountCalculationService calculator = new DiscountCalculationService();

    private PromotionDetailsResponse activePromotion(OfferType type, String value, String currency,
                                                     String minimum, String maximum) {
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        promotion.setPromoCode("SAVE");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 0, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 12, 31, 23, 59));
        promotion.setOfferVersionNumber(1L);
        promotion.setOfferType(type);
        promotion.setDiscountValue(new BigDecimal(value));
        promotion.setCurrency(currency);
        promotion.setMinimumCartValue(new BigDecimal(minimum));
        promotion.setMaximumDiscountAmount(maximum == null ? null : new BigDecimal(maximum));
        return promotion;
    }

    @Test
    void calculatesPercentageDiscountWithoutCap() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.PERCENTAGE, "20", "INR", "500", null);

        // Act
        BigDecimal result = calculator.calculateDiscount(promotion, new BigDecimal("2000.00"), "INR");

        // Assert
        assertEquals(new BigDecimal("400.00"), result);
    }

    @Test
    void calculatesFlatDiscount() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "150", "INR", "500", null);

        // Act
        BigDecimal result = calculator.calculateDiscount(promotion, new BigDecimal("1000.00"), "INR");

        // Assert
        assertEquals(new BigDecimal("150.00"), result);
    }

    @Test
    void appliesMaximumDiscountCapToPercentageOffer() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.PERCENTAGE, "50", "INR", "500", "300");

        // Act
        BigDecimal result = calculator.calculateDiscount(promotion, new BigDecimal("1000.00"), "INR");

        // Assert
        assertEquals(new BigDecimal("300.00"), result);
    }

    @Test
    void discountNeverExceedsCartAmountForFlatOffer() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "1000", "INR", "100", null);

        // Act
        BigDecimal result = calculator.calculateDiscount(promotion, new BigDecimal("200.00"), "INR");

        // Assert
        assertEquals(new BigDecimal("200.00"), result);
    }

    @Test
    void rejectsNullPromotion() {
        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(null, new BigDecimal("100"), "INR"));
    }

    @Test
    void rejectsZeroOrNegativeCartAmount() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "100", "INR", "1", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, BigDecimal.ZERO, "INR"));
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("-1"), "INR"));
    }

    @Test
    void rejectsCartBelowMinimumValue() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "100", "INR", "1000", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("999.00"), "INR"));
    }

    @Test
    void rejectsCurrencyMismatch() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "100", "INR", "100", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("500.00"), "USD"));
    }

    @Test
    void rejectsCartAmountWithExcessCurrencyPrecision() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.FLAT, "1", "INR", "1", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("10.001"), "INR"));
    }

    @Test
    void rejectsPercentageAboveOneHundred() {
        // Arrange
        PromotionDetailsResponse promotion = activePromotion(OfferType.PERCENTAGE, "101", "INR", "1", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(promotion, new BigDecimal("100.00"), "INR"));
    }

    @Test
    void rejectsMissingOrNonPositiveDiscountTerms() {
        // Arrange
        PromotionDetailsResponse missing = activePromotion(OfferType.FLAT, "1", "INR", "1", null);
        missing.setDiscountValue(null);
        PromotionDetailsResponse zero = activePromotion(OfferType.FLAT, "0", "INR", "1", null);

        // Act / Assert
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(missing, new BigDecimal("100.00"), "INR"));
        assertThrows(PromotionEligibilityException.class,
                () -> calculator.calculateDiscount(zero, new BigDecimal("100.00"), "INR"));
    }
}