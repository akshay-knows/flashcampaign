package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RedemptionRequestHasherTest {

    private final RedemptionRequestHasher hasher = new RedemptionRequestHasher();

    @Test
    void generateHashIsStableForSameRequest() {
        // Arrange
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-10");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-50");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");

        // Act
        String firstHash = hasher.generateHash(request);
        String secondHash = hasher.generateHash(request);

        // Assert
        assertEquals(firstHash, secondHash);
        assertEquals(64, firstHash.length());
    }

    @Test
    void generateHashNormalizesCaseWhitespaceAndDecimalScale() {
        // Arrange
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId(" CUST-10 ");
        first.setPromoCode("save20");
        first.setCartReference(" CART-50 ");
        first.setCartAmount(new BigDecimal("100.00"));
        first.setCurrency("inr");

        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-10");
        second.setPromoCode("SAVE20");
        second.setCartReference("CART-50");
        second.setCartAmount(new BigDecimal("100"));
        second.setCurrency("INR");

        // Act
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // Assert
        assertEquals(firstHash, secondHash);
    }

    @Test
    void generateHashChangesWhenAnyBusinessFieldChanges() {
        // Arrange
        CreateRedemptionRequest original = new CreateRedemptionRequest();
        original.setCustomerId("CUST-10");
        original.setPromoCode("SAVE20");
        original.setCartReference("CART-50");
        original.setCartAmount(new BigDecimal("100"));
        original.setCurrency("INR");

        CreateRedemptionRequest changed = new CreateRedemptionRequest();
        changed.setCustomerId("CUST-10");
        changed.setPromoCode("SAVE20");
        changed.setCartReference("CART-51");
        changed.setCartAmount(new BigDecimal("100"));
        changed.setCurrency("INR");

        // Act / Assert
        assertNotEquals(hasher.generateHash(original), hasher.generateHash(changed));
    }

    @Test
    void generateHashUsesLengthPrefixesToAvoidDelimiterCollision() {
        // Arrange
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("AB");
        first.setPromoCode("C");
        first.setCartReference("D");
        first.setCartAmount(new BigDecimal("1"));
        first.setCurrency("INR");

        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("A");
        second.setPromoCode("BC");
        second.setCartReference("D");
        second.setCartAmount(new BigDecimal("1"));
        second.setCurrency("INR");

        // Act / Assert
        assertNotEquals(hasher.generateHash(first), hasher.generateHash(second));
    }
}