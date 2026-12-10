package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class CampaignController {

    private final CampaignService campaignService;

    // ============================================================
    // ADMIN APIs
    // ============================================================

    /*
     * Create a new Campaign.
     *
     * POST /api/v1/admin/campaigns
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
     */
    @PostMapping("/admin/campaigns")
    public ResponseEntity<CampaignResponse> createCampaign(
            @Valid @RequestBody CreateCampaignRequest request) {

        log.info(
                "REST request received to create campaign. campaignCode={}",
                request.getCampaignCode()
        );

        CampaignResponse response =
                campaignService.createCampaign(request);

        log.info(
                "Campaign created successfully. campaignId={}, campaignCode={}",
                response.getId(),
                response.getCampaignCode()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /*
     * Retrieve campaigns using optional filters and pagination.
     *
     * GET /api/v1/admin/campaigns
     *
     * Example:
     * /api/v1/admin/campaigns?status=ACTIVE&campaignName=summer&page=0&size=20
     *
     * Optional filters:
     * status
     * campaignName
     * startDateFrom
     * endDateUntil
     *
     * Pagination:
     * page, size, sort
     */
    @GetMapping("/admin/campaigns")
    public ResponseEntity<Page<CampaignResponse>> getAllCampaigns(
            @Valid @ModelAttribute CampaignFilterRequest filters,
            @PageableDefault(
                    size = 20,
                    sort = "createdAt",
                    direction = Sort.Direction.DESC
            ) Pageable pageable) {

        log.info("REST request received to retrieve campaigns with filters.");

        Page<CampaignResponse> response =
                campaignService.getAllCampaigns(filters, pageable);

        log.info(
                "Campaign list retrieved. totalElements={}, pageNumber={}",
                response.getTotalElements(),
                response.getNumber()
        );

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve a Campaign using its unique campaign code.
     *
     * GET /api/v1/admin/campaigns/{campaignCode}
     */
    @GetMapping("/admin/campaigns/{campaignCode}")
    public ResponseEntity<CampaignResponse> getCampaignByCode(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received to retrieve campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.getCampaignByCode(campaignCode);

        return ResponseEntity.ok(response);
    }

    /*
     * Update an existing DRAFT campaign.
     *
     * PUT /api/v1/admin/campaigns/{campaignCode}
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
     */
    @PutMapping("/admin/campaigns/{campaignCode}")
    public ResponseEntity<CampaignResponse> updateCampaign(
            @PathVariable @NotBlank String campaignCode,
            @Valid @RequestBody UpdateCampaignRequest request) {

        log.info(
                "REST request received to update campaign. campaignCode={}, version={}",
                campaignCode,
                request.getVersion()
        );

        CampaignResponse response =
                campaignService.updateCampaign(campaignCode, request);

        log.info(
                "Campaign updated successfully. campaignCode={}, version={}",
                campaignCode,
                response.getVersion()
        );

        return ResponseEntity.ok(response);
    }

    /*
     * Activate a DRAFT or INACTIVE campaign.
     *
     * POST /api/v1/admin/campaigns/{campaignCode}/activate
     */
    @PostMapping("/admin/campaigns/{campaignCode}/activate")
    public ResponseEntity<CampaignResponse> activateCampaign(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received to activate campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.activateCampaign(campaignCode);

        log.info("Campaign activated successfully. campaignCode={}",
                campaignCode);

        return ResponseEntity.ok(response);
    }

    /*
     * Deactivate an ACTIVE campaign.
     *
     * POST /api/v1/admin/campaigns/{campaignCode}/deactivate
     */
    @PostMapping("/admin/campaigns/{campaignCode}/deactivate")
    public ResponseEntity<CampaignResponse> deactivateCampaign(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received to deactivate campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.deactivateCampaign(campaignCode);

        log.info("Campaign deactivated successfully. campaignCode={}",
                campaignCode);

        return ResponseEntity.ok(response);
    }

    /*
     * Clone an existing Campaign.
     *
     * POST /api/v1/admin/campaigns/{campaignCode}/clone
     *
     * Sample request payload:
     *
     * {
     *   "campaignCode": "SUMMER2028",
     *   "campaignName": "Summer Sale 2028",
     *   "promoCode": "SUMMER28",
     *   "description": "New summer campaign",
     *   "startAt": "2028-01-01T00:00:00",
     *   "endAt": "2028-01-31T23:59:59"
     * }
     */
    @PostMapping("/admin/campaigns/{campaignCode}/clone")
    public ResponseEntity<CampaignResponse> cloneCampaign(
            @PathVariable @NotBlank String campaignCode,
            @Valid @RequestBody CloneCampaignRequest request) {

        log.info(
                "REST request received to clone campaign. sourceCampaignCode={}, newCampaignCode={}",
                campaignCode,
                request.getCampaignCode()
        );

        CampaignResponse response =
                campaignService.cloneCampaign(campaignCode, request);

        log.info(
                "Campaign cloned successfully. sourceCampaignCode={}, newCampaignCode={}",
                campaignCode,
                response.getCampaignCode()
        );

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ============================================================
    // CUSTOMER-FACING APIs
    // ============================================================

    /*
     * Retrieve currently available campaigns.
     *
     * GET /api/v1/campaigns/active?page=0&size=20
     *
     * Only ACTIVE campaigns within their configured date range
     * are returned.
     */
    @GetMapping("/campaigns/active")
    public ResponseEntity<Page<CampaignResponse>> getActiveCampaigns(
            @PageableDefault(
                    size = 20,
                    sort = "startAt",
                    direction = Sort.Direction.ASC
            ) Pageable pageable) {

        log.info("REST request received to retrieve active campaigns.");

        Page<CampaignResponse> response =
                campaignService.getActiveCampaigns(pageable);

        log.info(
                "Active campaigns retrieved. totalElements={}",
                response.getTotalElements()
        );

        return ResponseEntity.ok(response);
    }

    /*
     * Retrieve a specific publicly available campaign.
     *
     * GET /api/v1/campaigns/{campaignCode}
     *
     * The campaign must be ACTIVE and within its scheduled dates.
     */
    @GetMapping("/campaigns/{campaignCode}")
    public ResponseEntity<CampaignResponse> getPublicCampaign(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received for public campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.getPublicCampaign(campaignCode);

        return ResponseEntity.ok(response);
    }

    // ============================================================
    // INTERNAL API - REDEMPTION SERVICE
    // ============================================================

    /*
     * Retrieve promotion details using a promo code.
     *
     * GET /api/v1/internal/promotions/{promoCode}
     *
     * Used by the Promotion Redemption Service to retrieve
     * campaign and associated offer information.
     *
     * This endpoint is intended for authenticated service-to-service
     * communication, not direct public access.
     */
    @GetMapping("/internal/promotions/{promoCode}")
    public ResponseEntity<CampaignPromotionDetailsResponse>
    getPromotionDetailsByPromoCode(
            @PathVariable @NotBlank String promoCode) {

        log.info(
                "Internal REST request received to retrieve promotion details."
        );

        CampaignPromotionDetailsResponse response =
                campaignService.getPromotionDetailsByPromoCode(promoCode);

        log.info(
                "Promotion details retrieved successfully for internal request."
        );

        return ResponseEntity.ok(response);
    }
}
