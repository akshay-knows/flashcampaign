package com.flashcampaign.redemption.redemption.mapper;

import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class RedemptionMapperTest {

    private final RedemptionMapper mapper = new RedemptionMapper();

    @Test
    void toResponseMapsRedemptionAndCalculatesPayableAmount() {
        // Arrange
        LocalDateTime expiry = LocalDateTime.of(2027, 1, 1, 10, 10);
        Redemption redemption = Redemption.builder()
                .id(7L).reservationCode("RSV-ABC").customerId("CUST-1")
                .campaignCode("CMP-1").promoCode("SAVE20").cartReference("CART-1")
                .orderReference("ORDER-1").cartAmount(new BigDecimal("1000.00"))
                .discountAmount(new BigDecimal("200.00")).currency("INR")
                .offerVersionNumber(2L).offerType(OfferType.PERCENTAGE)
                .status(RedemptionStatus.CONFIRMED).expiresAt(expiry)
                .confirmedAt(expiry).build();

        // Act
        RedemptionResponse response = mapper.toResponse(redemption);

        // Assert
        assertEquals(7L, response.getId());
        assertEquals("RSV-ABC", response.getReservationCode());
        assertEquals("CUST-1", response.getCustomerId());
        assertEquals("CMP-1", response.getCampaignCode());
        assertEquals(new BigDecimal("1000.00"), response.getCartAmount());
        assertEquals(new BigDecimal("200.00"), response.getDiscountAmount());
        assertEquals(new BigDecimal("800.00"), response.getPayableAmount());
        assertEquals("INR", response.getCurrency());
        assertEquals(RedemptionStatus.CONFIRMED, response.getStatus());
        assertEquals(expiry, response.getConfirmedAt());
    }
}