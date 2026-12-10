package com.flashcampaign.catalog.offer.dto.response;

import com.flashcampaign.catalog.offer.enums.OfferStatus;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
public class OfferResponse {

    private Long id;
    private String offerCode;
    private String offerName;
    private String description;
    private OfferStatus status;
    private Long latestVersionNumber;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}