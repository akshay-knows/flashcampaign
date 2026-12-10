package com.flashcampaign.catalog.offer.mapper;

import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import org.springframework.stereotype.Component;

@Component
public class OfferMapper {

    // Convert create request into Offer entity
    public Offer mapToEntity(CreateOfferRequest request) {

        return Offer.builder()
                .offerCode(request.getOfferCode())
                .offerName(request.getOfferName())
                .description(request.getDescription())
                .build();
    }

    // Convert offer terms into a new immutable version entity
    public OfferVersion mapToVersionEntity(
            OfferTermsRequest request,
            Offer offer,
            Long versionNumber) {

        return OfferVersion.builder()
                .offer(offer)
                .versionNumber(versionNumber)
                .offerType(request.getOfferType())
                .discountValue(request.getDiscountValue())
                .currency(request.getCurrency())
                .minimumCartValue(request.getMinimumCartValue())
                .maximumDiscountAmount(request.getMaximumDiscountAmount())
                .build();
    }

    // Convert Offer entity into response DTO
    public OfferResponse mapToResponse(
            Offer offer,
            Long latestVersionNumber) {

        return OfferResponse.builder()
                .id(offer.getId())
                .offerCode(offer.getOfferCode())
                .offerName(offer.getOfferName())
                .description(offer.getDescription())
                .status(offer.getStatus())
                .latestVersionNumber(latestVersionNumber)
                .createdAt(offer.getCreatedAt())
                .updatedAt(offer.getUpdatedAt())
                .build();
    }

    // Convert OfferVersion entity into response DTO
    public OfferVersionResponse mapToVersionResponse(OfferVersion version) {

        return OfferVersionResponse.builder()
                .id(version.getId())
                .offerId(version.getOffer().getId())
                .offerCode(version.getOffer().getOfferCode())
                .versionNumber(version.getVersionNumber())
                .offerType(version.getOfferType())
                .discountValue(version.getDiscountValue())
                .currency(version.getCurrency())
                .minimumCartValue(version.getMinimumCartValue())
                .maximumDiscountAmount(version.getMaximumDiscountAmount())
                .createdAt(version.getCreatedAt())
                .build();
    }
}