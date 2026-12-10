package com.flashcampaign.catalog.offer.dto.response;

import com.flashcampaign.catalog.offer.enums.OfferType;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class OfferVersionResponse {

    private Long id;
    private Long offerId;
    private String offerCode;
    private Long versionNumber;;

    private OfferType offerType;
    private BigDecimal discountValue;
    private String currency;

    private BigDecimal minimumCartValue;
    private BigDecimal maximumDiscountAmount;

    private LocalDateTime createdAt;
}