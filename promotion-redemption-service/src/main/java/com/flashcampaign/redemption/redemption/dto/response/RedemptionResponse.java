package com.flashcampaign.redemption.redemption.dto.response;

import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class RedemptionResponse {

    private Long id;

    private String reservationCode;

    private String customerId;

    private String campaignCode;

    private String promoCode;

    private String cartReference;

    private String orderReference;

    private BigDecimal cartAmount;

    private BigDecimal discountAmount;

    private BigDecimal payableAmount;

    private String currency;

    private Long offerVersionNumber;

    private RedemptionStatus status;

    private LocalDateTime expiresAt;

    private LocalDateTime confirmedAt;

    private LocalDateTime releasedAt;

    private LocalDateTime expiredAt;

    private LocalDateTime createdAt;
}