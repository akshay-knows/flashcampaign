package com.flashcampaign.redemption.redemption.mapper;

import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Slf4j
@Component
public class RedemptionMapper {

    /*
     * Converts Redemption entity into RedemptionResponse.
     *
     * Payable amount is calculated as:
     *
     * Cart Amount - Discount Amount
     *
     * Example:
     * Cart Amount     = INR 2000
     * Discount Amount = INR 400
     * Payable Amount  = INR 1600
     */
    public RedemptionResponse toResponse(Redemption redemption) {

        log.debug(
                "Mapping Redemption entity to response. reservationCode={}, status={}",
                redemption.getReservationCode(),
                redemption.getStatus()
        );

        BigDecimal payableAmount =
                redemption.getCartAmount()
                        .subtract(redemption.getDiscountAmount());

        return RedemptionResponse.builder()
                .id(redemption.getId())
                .reservationCode(redemption.getReservationCode())
                .customerId(redemption.getCustomerId())
                .campaignCode(redemption.getCampaignCode())
                .promoCode(redemption.getPromoCode())
                .cartReference(redemption.getCartReference())
                .orderReference(redemption.getOrderReference())
                .cartAmount(redemption.getCartAmount())
                .discountAmount(redemption.getDiscountAmount())
                .payableAmount(payableAmount)
                .currency(redemption.getCurrency())
                .offerVersionNumber(redemption.getOfferVersionNumber())
                .status(redemption.getStatus())
                .expiresAt(redemption.getExpiresAt())
                .confirmedAt(redemption.getConfirmedAt())
                .releasedAt(redemption.getReleasedAt())
                .expiredAt(redemption.getExpiredAt())
                .createdAt(redemption.getCreatedAt())
                .build();
    }
}