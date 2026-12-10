package com.flashcampaign.catalog.campaign.service;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.mapper.CampaignMapper;
import com.flashcampaign.catalog.campaign.repository.CampaignRepository;
import com.flashcampaign.catalog.campaign.specification.CampaignSpecification;
import com.flashcampaign.catalog.common.exception.ResourceNotFoundException;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.repository.OfferRepository;
import com.flashcampaign.catalog.offer.repository.OfferVersionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Slf4j
@Service
@RequiredArgsConstructor
public class CampaignServiceImpl implements CampaignService {

    private final CampaignRepository campaignRepository;
    private final OfferRepository offerRepository;
    private final OfferVersionRepository offerVersionRepository;
    private final CampaignMapper campaignMapper;

    // ============================================================
    // CREATE CAMPAIGN
    // ============================================================

    /*
     * Endpoint: POST /api/v1/admin/campaigns
     *
     * Sample request payload:
     *
     * {
     *   "campaignCode": "SUMMER2027",
     *   "campaignName": "Summer Sale Campaign",
     *   "promoCode": "SUMMER20",
     *   "description": "Summer promotional campaign",
     *   "startAt": "2027-01-01T00:00:00",
     *   "endAt": "2027-01-31T23:59:59",
     *   "offerId": 1,
     *   "offerVersionNumber": 1
     * }
     *
     * Creates a Campaign with a reference to an exact immutable
     * OfferVersion. The Campaign starts in DRAFT status.
     */

    @Override
    @Transactional
    public CampaignResponse createCampaign(CreateCampaignRequest request) {

        log.info("Starting campaign creation. campaignCode={}",
                request.getCampaignCode());

        // Step 1: Validate campaign date range.
        validateDateRange(request.getStartAt(), request.getEndAt());

        // Step 2: Check duplicate campaign code.
        if (campaignRepository.existsByCampaignCode(request.getCampaignCode())) {

            log.warn("Campaign creation rejected. Duplicate campaignCode={}",
                    request.getCampaignCode());

            throw new IllegalArgumentException(
                    "Campaign already exists with code: "
                            + request.getCampaignCode()
            );
        }

        // Step 3: Check duplicate promo code.
        if (campaignRepository.existsByPromoCode(request.getPromoCode())) {

            log.warn("Campaign creation rejected due to duplicate promoCode.");

            throw new IllegalArgumentException(
                    "A campaign already exists with the supplied promo code."
            );
        }

        // Step 4: Retrieve the exact active OfferVersion.
        OfferVersion offerVersion = getActiveOfferVersion(
                request.getOfferId(),
                request.getOfferVersionNumber()
        );

        // Step 5: Map request to Campaign entity.
        Campaign campaign = campaignMapper.toEntity(
                request,
                offerVersion
        );

        // Step 6: Save Campaign.
        Campaign savedCampaign = campaignRepository.save(campaign);

        log.info(
                "Campaign created successfully. campaignId={}, campaignCode={}, offerVersion={}",
                savedCampaign.getId(),
                savedCampaign.getCampaignCode(),
                offerVersion.getVersionNumber()
        );

        // Step 7: Return response.
        return campaignMapper.toResponse(savedCampaign);
    }

    // ============================================================
    // GET ALL CAMPAIGNS WITH FILTERS AND PAGINATION
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public Page<CampaignResponse> getAllCampaigns(
            CampaignFilterRequest filters,
            Pageable pageable) {

        log.info("Fetching campaigns with filters and pagination.");

        log.debug(
                "Campaign filters: status={}, campaignName={}, startDateFrom={}, endDateUntil={}",
                filters != null ? filters.getStatus() : null,
                filters != null ? filters.getCampaignName() : null,
                filters != null ? filters.getStartDateFrom() : null,
                filters != null ? filters.getEndDateUntil() : null
        );

        // Step 1: Build dynamic campaign specification.
        var specification = CampaignSpecification.withFilters(filters);

        // Step 2: Retrieve paginated Campaign entities.
        Page<Campaign> campaigns =
                campaignRepository.findAll(specification, pageable);

        // Step 3: Map entities to response DTOs.
        Page<CampaignResponse> responses =
                campaigns.map(campaignMapper::toResponse);

        log.info(
                "Campaign retrieval completed. totalElements={}, currentPage={}",
                responses.getTotalElements(),
                responses.getNumber()
        );

        return responses;
    }

    // ============================================================
    // GET CAMPAIGN BY CODE
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public CampaignResponse getCampaignByCode(String campaignCode) {

        log.info("Fetching campaign by campaignCode={}", campaignCode);

        // Step 1: Retrieve Campaign.
        Campaign campaign = findCampaignByCode(campaignCode);

        // Step 2: Map entity to response.
        CampaignResponse response =
                campaignMapper.toResponse(campaign);

        log.info("Campaign retrieved successfully. campaignCode={}",
                campaignCode);

        return response;
    }

    // ============================================================
    // UPDATE CAMPAIGN
    // ============================================================

    /*
     * Endpoint: PUT /api/v1/admin/campaigns/{campaignCode}
     *
     * Sample request payload:
     *
     * {
     *   "version": 0,
     *   "campaignName": "Updated Summer Sale",
     *   "promoCode": "SUMMER25",
     *   "description": "Updated summer campaign",
     *   "startAt": "2027-01-05T00:00:00",
     *   "endAt": "2027-02-05T23:59:59",
     *   "offerId": 1,
     *   "offerVersionNumber": 2
     * }
     *
     * Only DRAFT campaigns can be updated.
     * The version field is used for optimistic locking.
     */

    @Override
    @Transactional
    public CampaignResponse updateCampaign(
            String campaignCode,
            UpdateCampaignRequest request) {

        log.info("Starting campaign update. campaignCode={}", campaignCode);

        // Step 1: Retrieve Campaign.
        Campaign campaign = findCampaignByCode(campaignCode);

        // Step 2: Verify campaign status.
        if (campaign.getStatus() != CampaignStatus.DRAFT) {

            log.warn(
                    "Campaign update rejected. campaignCode={}, status={}",
                    campaignCode,
                    campaign.getStatus()
            );

            throw new IllegalStateException(
                    "Only DRAFT campaigns can be updated."
            );
        }

        // Step 3: Validate optimistic locking version.
        if (!campaign.getVersion().equals(request.getVersion())) {

            log.warn(
                    "Campaign update rejected due to stale version. campaignCode={}, currentVersion={}, requestVersion={}",
                    campaignCode,
                    campaign.getVersion(),
                    request.getVersion()
            );

            throw new IllegalStateException(
                    "Campaign was modified by another request. "
                            + "Please retrieve the latest campaign version."
            );
        }

        // Step 4: Validate campaign date range.
        validateDateRange(request.getStartAt(), request.getEndAt());

        // Step 5: Check promo code uniqueness.
        if (campaignRepository.existsByPromoCodeAndCampaignCodeNot(
                request.getPromoCode(),
                campaignCode)) {

            log.warn("Campaign update rejected due to duplicate promo code.");

            throw new IllegalArgumentException(
                    "Promo code is already assigned to another campaign."
            );
        }

        // Step 6: Retrieve the exact active OfferVersion.
        OfferVersion offerVersion = getActiveOfferVersion(
                request.getOfferId(),
                request.getOfferVersionNumber()
        );

        // Step 7: Update Campaign entity.
        campaignMapper.updateEntity(
                request,
                campaign,
                offerVersion
        );

        // Step 8: Save and flush to apply optimistic locking.
        Campaign updatedCampaign =
                campaignRepository.saveAndFlush(campaign);

        log.info(
                "Campaign updated successfully. campaignCode={}, newVersion={}",
                campaignCode,
                updatedCampaign.getVersion()
        );

        // Step 9: Return response.
        return campaignMapper.toResponse(updatedCampaign);
    }

    // ============================================================
    // ACTIVATE CAMPAIGN
    // ============================================================

    @Override
    @Transactional
    public CampaignResponse activateCampaign(String campaignCode) {

        log.info("Starting campaign activation. campaignCode={}",
                campaignCode);

        // Step 1: Retrieve Campaign.
        Campaign campaign = findCampaignByCode(campaignCode);

        // Step 2: Validate current status.
        if (campaign.getStatus() == CampaignStatus.ACTIVE) {

            log.warn("Campaign is already active. campaignCode={}",
                    campaignCode);

            throw new IllegalStateException(
                    "Campaign is already active."
            );
        }

        if (campaign.getStatus() == CampaignStatus.EXPIRED) {

            log.warn("Expired campaign cannot be activated. campaignCode={}",
                    campaignCode);

            throw new IllegalStateException(
                    "Expired campaigns cannot be activated."
            );
        }

        // Step 3: Ensure campaign has not already ended.
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        if (!campaign.getEndAt().isAfter(now)) {

            log.warn("Campaign activation rejected because end date has passed. campaignCode={}",
                    campaignCode);

            throw new IllegalStateException(
                    "Campaign cannot be activated because its end date has passed."
            );
        }

        // Step 4: Change status to ACTIVE.
        campaign.setStatus(CampaignStatus.ACTIVE);

        // Step 5: Save and flush the status change.
        Campaign activatedCampaign =
                campaignRepository.saveAndFlush(campaign);

        log.info("Campaign activated successfully. campaignCode={}",
                campaignCode);

        // Step 6: Return response.
        return campaignMapper.toResponse(activatedCampaign);
    }

    // ============================================================
    // DEACTIVATE CAMPAIGN
    // ============================================================

    @Override
    @Transactional
    public CampaignResponse deactivateCampaign(String campaignCode) {

        log.info("Starting campaign deactivation. campaignCode={}",
                campaignCode);

        // Step 1: Retrieve Campaign.
        Campaign campaign = findCampaignByCode(campaignCode);

        // Step 2: Validate current status.
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {

            log.warn(
                    "Campaign deactivation rejected. campaignCode={}, status={}",
                    campaignCode,
                    campaign.getStatus()
            );

            throw new IllegalStateException(
                    "Only ACTIVE campaigns can be deactivated."
            );
        }

        // Step 3: Change status to INACTIVE.
        campaign.setStatus(CampaignStatus.INACTIVE);

        // Step 4: Save and flush status change.
        Campaign deactivatedCampaign =
                campaignRepository.saveAndFlush(campaign);

        log.info("Campaign deactivated successfully. campaignCode={}",
                campaignCode);

        // Step 5: Return response.
        return campaignMapper.toResponse(deactivatedCampaign);
    }

    // ============================================================
    // CLONE CAMPAIGN
    // ============================================================

    /*
     * Endpoint: POST /api/v1/admin/campaigns/{campaignCode}/clone
     *
     * Sample request payload:
     *
     * {
     *   "campaignCode": "SUMMER2028",
     *   "campaignName": "Summer Sale 2028",
     *   "promoCode": "SUMMER28",
     *   "description": "Cloned summer campaign for 2028",
     *   "startAt": "2028-01-01T00:00:00",
     *   "endAt": "2028-01-31T23:59:59"
     * }
     *
     * Clones the campaign configuration and retains the same
     * immutable OfferVersion reference.
     *
     * The cloned Campaign always starts in DRAFT status.
     */

    @Override
    @Transactional
    public CampaignResponse cloneCampaign(
            String campaignCode,
            CloneCampaignRequest request) {

        log.info("Starting campaign cloning. sourceCampaignCode={}",
                campaignCode);

        // Step 1: Retrieve source Campaign.
        Campaign sourceCampaign = findCampaignByCode(campaignCode);

        // Step 2: Validate new campaign date range.
        validateDateRange(request.getStartAt(), request.getEndAt());

        // Step 3: Check duplicate campaign code.
        if (campaignRepository.existsByCampaignCode(request.getCampaignCode())) {

            log.warn("Campaign cloning rejected. Duplicate campaignCode={}",
                    request.getCampaignCode());

            throw new IllegalArgumentException(
                    "Campaign already exists with code: "
                            + request.getCampaignCode()
            );
        }

        // Step 4: Check duplicate promo code.
        if (campaignRepository.existsByPromoCode(request.getPromoCode())) {

            log.warn("Campaign cloning rejected due to duplicate promo code.");

            throw new IllegalArgumentException(
                    "A campaign already exists with the supplied promo code."
            );
        }

        // Step 5: Verify the source Offer is still active.
        Offer sourceOffer = sourceCampaign.getOfferVersion().getOffer();

        if (sourceOffer.getStatus() != OfferStatus.ACTIVE) {

            log.warn(
                    "Campaign cloning rejected because source offer is inactive. offerCode={}",
                    sourceOffer.getOfferCode()
            );

            throw new IllegalStateException(
                    "Cannot clone campaign because its associated offer is inactive."
            );
        }

        // Step 6: Build the cloned Campaign.
        Campaign clonedCampaign = Campaign.builder()
                .campaignCode(request.getCampaignCode())
                .campaignName(request.getCampaignName())
                .promoCode(request.getPromoCode())
                .description(request.getDescription())
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .offerVersion(sourceCampaign.getOfferVersion())
                .status(CampaignStatus.DRAFT)
                .build();

        // Step 7: Save cloned Campaign.
        Campaign savedCampaign =
                campaignRepository.save(clonedCampaign);

        log.info(
                "Campaign cloned successfully. sourceCampaignCode={}, newCampaignCode={}, newCampaignId={}",
                campaignCode,
                savedCampaign.getCampaignCode(),
                savedCampaign.getId()
        );

        // Step 8: Return response.
        return campaignMapper.toResponse(savedCampaign);
    }

    // ============================================================
    // GET ACTIVE CAMPAIGNS
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public Page<CampaignResponse> getActiveCampaigns(Pageable pageable) {

        log.info("Fetching currently active campaigns.");

        // Step 1: Get current UTC time.
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        // Step 2: Retrieve campaigns that are ACTIVE and within date range.
        Page<Campaign> campaigns =
                campaignRepository
                        .findByStatusAndStartAtLessThanEqualAndEndAtGreaterThanEqual(
                                CampaignStatus.ACTIVE,
                                now,
                                now,
                                pageable
                        );

        // Step 3: Map entities to response DTOs.
        Page<CampaignResponse> responses =
                campaigns.map(campaignMapper::toResponse);

        log.info(
                "Active campaign retrieval completed. totalElements={}",
                responses.getTotalElements()
        );

        return responses;
    }

    // ============================================================
    // GET PUBLIC CAMPAIGN
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public CampaignResponse getPublicCampaign(String campaignCode) {

        log.info("Fetching public campaign. campaignCode={}", campaignCode);

        // Step 1: Retrieve Campaign.
        Campaign campaign = findCampaignByCode(campaignCode);

        // Step 2: Validate campaign availability.
        validateCampaignAvailability(campaign);

        // Step 3: Map response.
        CampaignResponse response =
                campaignMapper.toResponse(campaign);

        log.info("Public campaign retrieved successfully. campaignCode={}",
                campaignCode);

        return response;
    }

    // ============================================================
    // GET PROMOTION DETAILS BY PROMO CODE
    // ============================================================

    @Override
    @Transactional(readOnly = true)
    public CampaignPromotionDetailsResponse getPromotionDetailsByPromoCode(
            String promoCode) {

        log.info("Fetching promotion details using promo code.");

        // Step 1: Retrieve Campaign using promo code.
        Campaign campaign = campaignRepository.findByPromoCode(promoCode)
                .orElseThrow(() -> {
                    log.warn("No campaign found for supplied promo code.");

                    return new ResourceNotFoundException(
                            "No campaign found for the supplied promo code."
                    );
                });

        // Step 2: Validate campaign availability.
        validateCampaignAvailability(campaign);

        // Step 3: Map promotion details.
        CampaignPromotionDetailsResponse response =
                campaignMapper.toPromotionDetailsResponse(campaign);

        log.info(
                "Promotion details retrieved successfully. campaignCode={}",
                campaign.getCampaignCode()
        );

        return response;
    }

    // ============================================================
    // PRIVATE HELPER METHODS
    // ============================================================

    /*
     * Retrieves a Campaign using its unique campaign code.
     */
    private Campaign findCampaignByCode(String campaignCode) {

        return campaignRepository.findByCampaignCode(campaignCode)
                .orElseThrow(() -> {
                    log.warn("Campaign not found. campaignCode={}",
                            campaignCode);

                    return new ResourceNotFoundException(
                            "Campaign not found with code: " + campaignCode
                    );
                });
    }

    /*
     * Retrieves an exact OfferVersion.
     *
     * A Campaign must reference a version belonging to an ACTIVE Offer
     * when the Campaign is created, updated, or cloned.
     */
    private OfferVersion getActiveOfferVersion(
            Long offerId,
            Long versionNumber) {

        log.debug(
                "Retrieving OfferVersion. offerId={}, versionNumber={}",
                offerId,
                versionNumber
        );

        // Retrieve Offer.
        Offer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> {
                    log.warn("Offer not found. offerId={}", offerId);

                    return new ResourceNotFoundException(
                            "Offer not found with ID: " + offerId
                    );
                });

        // Verify Offer status.
        if (offer.getStatus() != OfferStatus.ACTIVE) {

            log.warn(
                    "Offer is not active. offerId={}, status={}",
                    offerId,
                    offer.getStatus()
            );

            throw new IllegalStateException(
                    "Only ACTIVE offers can be associated with a campaign."
            );
        }

        // Retrieve the exact immutable version.
        OfferVersion offerVersion =
                offerVersionRepository
                        .findByOfferIdAndVersionNumber(
                                offerId,
                                versionNumber
                        )
                        .orElseThrow(() -> {
                            log.warn(
                                    "Offer version not found. offerId={}, versionNumber={}",
                                    offerId,
                                    versionNumber
                            );

                            return new ResourceNotFoundException(
                                    "Offer version " + versionNumber
                                            + " not found for offer ID: " + offerId
                            );
                        });

        log.debug(
                "OfferVersion retrieved successfully. offerId={}, versionNumber={}",
                offerId,
                versionNumber
        );

        return offerVersion;
    }

    /*
     * Ensures that Campaign end date is later than start date.
     */
    private void validateDateRange(
            LocalDateTime startAt,
            LocalDateTime endAt) {

        if (startAt == null || endAt == null || !endAt.isAfter(startAt)) {

            log.warn(
                    "Invalid campaign date range. startAt={}, endAt={}",
                    startAt,
                    endAt
            );

            throw new IllegalArgumentException(
                    "Campaign end date must be later than its start date."
            );
        }
    }

    /*
     * A campaign is publicly available only when:
     * 1. Its status is ACTIVE.
     * 2. Current UTC time is on or after startAt.
     * 3. Current UTC time is on or before endAt.
     */
    private void validateCampaignAvailability(Campaign campaign) {

        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        boolean isAvailable =
                campaign.getStatus() == CampaignStatus.ACTIVE
                        && !now.isBefore(campaign.getStartAt())
                        && !now.isAfter(campaign.getEndAt());

        if (!isAvailable) {

            log.warn(
                    "Campaign is not currently available. campaignCode={}, status={}",
                    campaign.getCampaignCode(),
                    campaign.getStatus()
            );

            throw new ResourceNotFoundException(
                    "Campaign is not currently available."
            );
        }
    }
}
