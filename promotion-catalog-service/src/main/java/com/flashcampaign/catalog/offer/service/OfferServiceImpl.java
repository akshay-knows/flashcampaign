package com.flashcampaign.catalog.offer.service;

import com.flashcampaign.catalog.common.exception.ResourceNotFoundException;
import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import com.flashcampaign.catalog.offer.mapper.OfferMapper;
import com.flashcampaign.catalog.offer.repository.OfferRepository;
import com.flashcampaign.catalog.offer.repository.OfferVersionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class OfferServiceImpl implements OfferService {

    private final OfferRepository offerRepository;
    private final OfferVersionRepository offerVersionRepository;
    private final OfferMapper mapper;
//------------Dependency Ends Here----------------------------------------


    /*
     * ============================================================
     * CREATE OFFER
     * ============================================================
     *
     * Endpoint: POST /api/v1/admin/offers
     *
     * Sample request payload:
     *
     * {
     *   "offerCode": "SUMMER10",
     *   "offerName": "Summer 10% Discount",
     *   "description": "Summer promotional discount",
     *   "initialVersion": {
     *     "offerType": "PERCENTAGE",
     *     "discountValue": 10,
     *     "currency": "INR",
     *     "minimumCartValue": 2000,
     *     "maximumDiscountAmount": 500
     *   }
     * }
     *
     * Creates an Offer and its initial immutable version (v1).
     */

    @Override
    @Transactional
    public OfferResponse createOffer(CreateOfferRequest request) {

        validateTerms(request.getInitialVersion());

        log.info("Starting offer creation. offerCode={}, offerName={}",
                request.getOfferCode(), request.getOfferName());

        // Step 1: Check duplicate offer code
        if (offerRepository.existsByOfferCode(request.getOfferCode())) {

            log.warn("Offer creation rejected. Duplicate offerCode={}",
                    request.getOfferCode());

            throw new IllegalArgumentException(
                    "Offer with offerCode: " + request.getOfferCode()
                            + " already exists"
            );
        }

        // Step 2: Map request to Offer entity
        Offer offer = mapper.mapToEntity(request);

        // Step 3: Save Offer
        Offer savedOffer = offerRepository.save(offer);

        log.info("Offer saved. offerId={}, offerCode={}, status={}",
                savedOffer.getId(),
                savedOffer.getOfferCode(),
                savedOffer.getStatus());

        // Step 4: Create initial OfferVersion (v1)
        OfferVersion offerVersion = mapper.mapToVersionEntity(
                request.getInitialVersion(),
                savedOffer,
                1L
        );

        // Step 5: Save initial version
        OfferVersion savedVersion =
                offerVersionRepository.save(offerVersion);

        log.info("Initial offer version saved. offerId={}, versionId={}, versionNumber={}",
                savedOffer.getId(),
                savedVersion.getId(),
                savedVersion.getVersionNumber());

        // Step 6: Return response
        OfferResponse response = mapper.mapToResponse(savedOffer, 1L);

        log.info("Offer creation completed. offerId={}, offerCode={}",
                savedOffer.getId(), savedOffer.getOfferCode());

        return response;
    }

    // ============================================================
    // GET OFFER BY ID
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public OfferResponse getOfferById(Long offerId) {

        log.info("Fetching offer by ID. offerId={}", offerId);

        // Step 1: Retrieve Offer
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Step 2: Retrieve latest version
        OfferVersion latestVersion = offerVersionRepository
                .findTopByOfferIdOrderByVersionNumberDesc(offerId)
                .orElseThrow(() -> {
                    log.error("No version found for offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "No version found for offer ID: " + offerId
                    );
                });

        // Step 3: Map response
        OfferResponse response = mapper.mapToResponse(
                offer,
                latestVersion.getVersionNumber()
        );

        log.info("Offer retrieved successfully. offerId={}, latestVersion={}",
                offerId, latestVersion.getVersionNumber());

        return response;
    }

    // ============================================================
    // GET OFFER BY CODE
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public OfferResponse getOfferByCode(String offerCode) {

        log.info("Fetching offer by offerCode={}", offerCode);

        // Step 1: Retrieve Offer
        Offer offer = offerRepository.findByOfferCode(offerCode)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerCode={}", offerCode);
                    return new ResourceNotFoundException(
                            "Offer not found with code: " + offerCode
                    );
                });

        // Step 2: Retrieve latest version
        OfferVersion latestVersion = offerVersionRepository
                .findTopByOfferIdOrderByVersionNumberDesc(offer.getId())
                .orElseThrow(() -> {
                    log.error("No version found for offerCode={}", offerCode);
                    return new ResourceNotFoundException(
                            "No version found for offer code: " + offerCode
                    );
                });

        // Step 3: Map response
        OfferResponse response = mapper.mapToResponse(
                offer,
                latestVersion.getVersionNumber()
        );

        log.info("Offer retrieved successfully. offerCode={}, latestVersion={}",
                offerCode, latestVersion.getVersionNumber());

        return response;
    }

    // ============================================================
    // GET ALL OFFERS
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<OfferResponse> getAllOffers() {

        log.info("Fetching all offers.");

        // Step 1: Retrieve all offers
        List<Offer> offers = offerRepository.findAll();

        if (offers.isEmpty()) {
            log.info("No offers found.");
            return List.of();
        }

        // Step 2: Retrieve latest version for each offer
        List<OfferResponse> responses = offers.stream()
                .map(offer -> {

                    OfferVersion latestVersion = offerVersionRepository
                            .findTopByOfferIdOrderByVersionNumberDesc(offer.getId())
                            .orElseThrow(() -> {
                                log.error("No version found for offerId={}",
                                        offer.getId());

                                return new ResourceNotFoundException(
                                        "No version found for offer ID: "
                                                + offer.getId()
                                );
                            });

                    return mapper.mapToResponse(
                            offer,
                            latestVersion.getVersionNumber()
                    );
                })
                .toList();

        log.info("Successfully retrieved {} offers.", responses.size());

        return responses;
    }

    // ============================================================
    // GET ALL OFFER VERSIONS
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public List<OfferVersionResponse> getOfferVersions(Long offerId) {

        log.info("Fetching version history. offerId={}", offerId);

        // Step 1: Verify Offer exists
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Step 2: Retrieve version history
        List<OfferVersion> versions =
                offerVersionRepository
                        .findAllByOfferIdOrderByVersionNumberDesc(offerId);

        // Step 3: Map entities to response DTOs
        List<OfferVersionResponse> responses = versions.stream()
                .map(mapper::mapToVersionResponse)
                .toList();

        log.info("Version history retrieved. offerCode={}, totalVersions={}",
                offer.getOfferCode(), responses.size());

        return responses;
    }

    // ============================================================
    // GET SPECIFIC OFFER VERSION
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public OfferVersionResponse getOfferVersion(
            Long offerId,
            Long versionNumber) {

        log.info("Fetching offer version. offerId={}, versionNumber={}",
                offerId, versionNumber);

        // Step 1: Verify Offer exists
        if (!offerRepository.existsById(offerId)) {
            log.warn("Offer not found. offerId={}", offerId);

            throw new ResourceNotFoundException(
                    "Offer not found with ID: " + offerId
            );
        }

        // Step 2: Retrieve requested version
        OfferVersion version = offerVersionRepository
                .findByOfferIdAndVersionNumber(offerId, versionNumber)
                .orElseThrow(() -> {
                    log.warn("Offer version not found. offerId={}, versionNumber={}",
                            offerId, versionNumber);

                    return new ResourceNotFoundException(
                            "Offer version " + versionNumber
                                    + " not found for offer ID: " + offerId
                    );
                });

        // Step 3: Map response
        OfferVersionResponse response =
                mapper.mapToVersionResponse(version);

        log.info("Offer version retrieved successfully. offerId={}, versionNumber={}",
                offerId, versionNumber);

        return response;
    }

    /*
     * ============================================================
     * CREATE OFFER VERSION
     * ============================================================
     *
     * Endpoint: POST /api/v1/admin/offers/{offerId}/versions
     *
     * Sample request payload:
     *
     * {
     *   "offerType": "PERCENTAGE",
     *   "discountValue": 15,
     *   "currency": "INR",
     *   "minimumCartValue": 2500,
     *   "maximumDiscountAmount": 700
     * }
     *
     * Creates a new immutable version.
     * Existing versions are never overwritten.
     */

    @Override
    @Transactional
    public OfferVersionResponse createOfferVersion(
            Long offerId,
            OfferTermsRequest request) {

        validateTerms(request);

        log.info("Starting new offer version creation. offerId={}", offerId);

        // Step 1: Retrieve Offer
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Step 2: Retrieve latest version
        OfferVersion latestVersion = offerVersionRepository
                .findTopByOfferIdOrderByVersionNumberDesc(offerId)
                .orElseThrow(() -> {
                    log.error("No existing version found for offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "No existing version found for offer ID: " + offerId
                    );
                });

        // Step 3: Calculate next version number
        Long nextVersionNumber = Math.addExact(
                latestVersion.getVersionNumber(), 1L
        );

        log.debug("New version number calculated. offerId={}, previousVersion={}, newVersion={}",
                offerId,
                latestVersion.getVersionNumber(),
                nextVersionNumber);

        // Step 4: Map request to immutable entity
        OfferVersion newVersion = mapper.mapToVersionEntity(
                request,
                offer,
                nextVersionNumber
        );

        // Step 5: Save new version
        OfferVersion savedVersion =
                offerVersionRepository.save(newVersion);

        log.info("New offer version created. offerId={}, versionId={}, versionNumber={}",
                offerId,
                savedVersion.getId(),
                savedVersion.getVersionNumber());

        // Step 6: Return response
        return mapper.mapToVersionResponse(savedVersion);
    }

    /**
     * Validates business rules shared by initial offers and later immutable versions.
     * Bean Validation handles required fields; this method enforces the percentage ceiling.
     */
    private void validateTerms(OfferTermsRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("Offer terms are required.");
        }

        if (request.getOfferType() == OfferType.PERCENTAGE
                && request.getDiscountValue() != null
                && request.getDiscountValue().compareTo(BigDecimal.valueOf(100)) > 0) {
            throw new IllegalArgumentException("Percentage discount cannot exceed 100.");
        }
    }

    // ============================================================
    // ACTIVATE OFFER
    // ============================================================

    @Override
    @Transactional
    public OfferResponse activateOffer(Long offerId) {

        log.info("Starting offer activation. offerId={}", offerId);

        // Step 1: Retrieve Offer
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Step 2: Validate current status
        if (offer.getStatus() == OfferStatus.ACTIVE) {
            log.warn("Offer is already active. offerId={}", offerId);

            throw new IllegalStateException(
                    "Offer is already active."
            );
        }

        // Step 3: Verify at least one version exists
        OfferVersion latestVersion = offerVersionRepository
                .findTopByOfferIdOrderByVersionNumberDesc(offerId)
                .orElseThrow(() -> {
                    log.error("Cannot activate offer without a version. offerId={}",
                            offerId);

                    return new IllegalStateException(
                            "Cannot activate an offer without an offer version."
                    );
                });

        // Step 4: Update status
        offer.setStatus(OfferStatus.ACTIVE);

        Offer savedOffer = offerRepository.save(offer);

        log.info("Offer activated successfully. offerId={}, offerCode={}, latestVersion={}",
                savedOffer.getId(),
                savedOffer.getOfferCode(),
                latestVersion.getVersionNumber());

        // Step 5: Return response
        return mapper.mapToResponse(
                savedOffer,
                latestVersion.getVersionNumber()
        );
    }

    // ============================================================
    // DEACTIVATE OFFER
    // ============================================================

    @Override
    @Transactional
    public OfferResponse deactivateOffer(Long offerId) {

        log.info("Starting offer deactivation. offerId={}", offerId);

        // Step 1: Retrieve Offer
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);
                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Step 2: Validate current status
        if (offer.getStatus() != OfferStatus.ACTIVE) {
            log.warn("Cannot deactivate offer. offerId={}, currentStatus={}",
                    offerId, offer.getStatus());

            throw new IllegalStateException(
                    "Only active offers can be deactivated."
            );
        }

        // Step 3: Retrieve latest version
        OfferVersion latestVersion = offerVersionRepository
                .findTopByOfferIdOrderByVersionNumberDesc(offerId)
                .orElseThrow(() -> {
                    log.error("No version found for offerId={}", offerId);

                    return new ResourceNotFoundException(
                            "No version found for offer ID: " + offerId
                    );
                });

        // Step 4: Update status
        offer.setStatus(OfferStatus.INACTIVE);

        Offer savedOffer = offerRepository.save(offer);

        log.info("Offer deactivated successfully. offerId={}, offerCode={}",
                savedOffer.getId(), savedOffer.getOfferCode());

        // Step 5: Return response
        return mapper.mapToResponse(
                savedOffer,
                latestVersion.getVersionNumber()
        );
    }
}
