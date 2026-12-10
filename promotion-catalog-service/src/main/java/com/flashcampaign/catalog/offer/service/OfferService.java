package com.flashcampaign.catalog.offer.service;

import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;

import java.util.List;

public interface OfferService {


    OfferResponse createOffer(CreateOfferRequest request);
    OfferResponse getOfferById(Long offerId);
    OfferResponse getOfferByCode(String offerCode);
    List<OfferResponse> getAllOffers();
    List<OfferVersionResponse> getOfferVersions(Long offerId);
      OfferVersionResponse getOfferVersion(
            Long offerId,
            Long versionNumber
    );

    // Create a new immutable version
    OfferVersionResponse createOfferVersion(
            Long offerId,
            OfferTermsRequest request
    );

    // Change offer lifecycle status
    OfferResponse activateOffer(Long offerId);

    OfferResponse deactivateOffer(Long offerId);
}