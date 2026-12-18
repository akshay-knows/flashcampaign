package com.flashcampaign.redemption.redemption.mapper;

import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class RedemptionMapperTest {

    private final RedemptionMapper mapper = new RedemptionMapper();

    @Test
    void toResponseMapsRedemptionAndCalculatesPayableAmount() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        LocalDateTime expiry = LocalDateTime.of(2027, 1, 1, 10, 10);
        Redemption redemption = Redemption.builder()
                .reservationCode("RSV-ABC").customerId("CUST-1")
                .campaignCode("CMP-1").promoCode("SAVE20").cartReference("CART-1")
                .orderReference("ORDER-1").cartAmount(new BigDecimal("1000.00"))
                .discountAmount(new BigDecimal("200.00")).currency("INR")
                .offerVersionNumber(2L).offerType(OfferType.PERCENTAGE)
                .status(RedemptionStatus.CONFIRMED).expiresAt(expiry)
                .confirmedAt(expiry).build();
        ReflectionTestUtils.setField(redemption, "id", 7L);

        // ACT
        RedemptionResponse response = mapper.toResponse(redemption);

        // ASSERT
        assertAll(
                () -> assertEquals(7L, response.getId()),
                () -> assertEquals("RSV-ABC", response.getReservationCode()),
                () -> assertEquals("CUST-1", response.getCustomerId()),
                () -> assertEquals("CMP-1", response.getCampaignCode()),
                () -> assertEquals("SAVE20", response.getPromoCode()),
                () -> assertEquals("CART-1", response.getCartReference()),
                () -> assertEquals("ORDER-1", response.getOrderReference()),
                () -> assertEquals(new BigDecimal("1000.00"), response.getCartAmount()),
                () -> assertEquals(new BigDecimal("200.00"), response.getDiscountAmount()),
                () -> assertEquals(new BigDecimal("800.00"), response.getPayableAmount()),
                () -> assertEquals("INR", response.getCurrency()),
                () -> assertEquals(2L, response.getOfferVersionNumber()),
                () -> assertEquals(RedemptionStatus.CONFIRMED, response.getStatus()),
                () -> assertEquals(expiry, response.getExpiresAt()),
                () -> assertEquals(expiry, response.getConfirmedAt())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }
}