package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class RedemptionRequestHasherTest {

    private final RedemptionRequestHasher hasher = new RedemptionRequestHasher();

    @Test
    void generateHashIsDeterministicForSameBusinessRequest() {
        // TEST TYPE: PRIMARY UTILITY TEST
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-10");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-50");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");

        // ACT
        String firstHash = hasher.generateHash(request);
        String secondHash = hasher.generateHash(request);

        // ASSERT
        assertEquals(firstHash, secondHash);
        assertEquals(64, firstHash.length());
        // VERIFY
        // Hash generation is deterministic and has no external collaborators.
    }

    @Test
    void generateHashNormalizesCaseWhitespaceAndDecimalScale() {
        // TEST TYPE: NORMALIZATION TEST
        // ARRANGE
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

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertEquals(firstHash, secondHash);
        // VERIFY
        // Both requests canonicalize to the same business input.
    }

    @Test
    void generateHashChangesWhenCustomerChanges() {
        // TEST TYPE: NEGATIVE / IDEMPOTENCY INPUT TEST
        // ARRANGE
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("CUST-10");
        first.setPromoCode("SAVE20");
        first.setCartReference("CART-50");
        first.setCartAmount(new BigDecimal("100"));
        first.setCurrency("INR");
        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-11");
        second.setPromoCode("SAVE20");
        second.setCartReference("CART-50");
        second.setCartAmount(new BigDecimal("100"));
        second.setCurrency("INR");

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // A different customer must not share an idempotency request fingerprint.
    }

    @Test
    void generateHashChangesWhenPromoCodeChanges() {
        // TEST TYPE: NEGATIVE / IDEMPOTENCY INPUT TEST
        // ARRANGE
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("CUST-10");
        first.setPromoCode("SAVE20");
        first.setCartReference("CART-50");
        first.setCartAmount(new BigDecimal("100"));
        first.setCurrency("INR");
        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-10");
        second.setPromoCode("SAVE25");
        second.setCartReference("CART-50");
        second.setCartAmount(new BigDecimal("100"));
        second.setCurrency("INR");

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // A different promotion must produce a different request fingerprint.
    }

    @Test
    void generateHashChangesWhenCartReferenceChanges() {
        // TEST TYPE: NEGATIVE / IDEMPOTENCY INPUT TEST
        // ARRANGE
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("CUST-10");
        first.setPromoCode("SAVE20");
        first.setCartReference("CART-50");
        first.setCartAmount(new BigDecimal("100"));
        first.setCurrency("INR");
        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-10");
        second.setPromoCode("SAVE20");
        second.setCartReference("CART-51");
        second.setCartAmount(new BigDecimal("100"));
        second.setCurrency("INR");

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // Different carts must not be treated as the same reservation request.
    }

    @Test
    void generateHashChangesWhenCartAmountChanges() {
        // TEST TYPE: NEGATIVE / IDEMPOTENCY INPUT TEST
        // ARRANGE
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("CUST-10");
        first.setPromoCode("SAVE20");
        first.setCartReference("CART-50");
        first.setCartAmount(new BigDecimal("100"));
        first.setCurrency("INR");
        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-10");
        second.setPromoCode("SAVE20");
        second.setCartReference("CART-50");
        second.setCartAmount(new BigDecimal("101"));
        second.setCurrency("INR");

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // Different cart values must produce different request fingerprints.
    }

    @Test
    void generateHashChangesWhenCurrencyChanges() {
        // TEST TYPE: NEGATIVE / IDEMPOTENCY INPUT TEST
        // ARRANGE
        CreateRedemptionRequest first = new CreateRedemptionRequest();
        first.setCustomerId("CUST-10");
        first.setPromoCode("SAVE20");
        first.setCartReference("CART-50");
        first.setCartAmount(new BigDecimal("100"));
        first.setCurrency("INR");
        CreateRedemptionRequest second = new CreateRedemptionRequest();
        second.setCustomerId("CUST-10");
        second.setPromoCode("SAVE20");
        second.setCartReference("CART-50");
        second.setCartAmount(new BigDecimal("100"));
        second.setCurrency("USD");

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // Currency is part of the canonical request and must affect the hash.
    }

    @Test
    void generateHashUsesLengthPrefixesToAvoidAmbiguousFieldBoundaries() {
        // TEST TYPE: EDGE-CASE / COLLISION-RESISTANCE TEST
        // ARRANGE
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

        // ACT
        String firstHash = hasher.generateHash(first);
        String secondHash = hasher.generateHash(second);

        // ASSERT
        assertNotEquals(firstHash, secondHash);
        // VERIFY
        // Distinct field boundaries remain distinct in the canonical representation.
    }
}