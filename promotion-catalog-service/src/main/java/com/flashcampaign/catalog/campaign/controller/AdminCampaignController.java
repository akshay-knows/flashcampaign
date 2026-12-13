package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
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
@RequestMapping("/api/v1/admin/campaigns")
public class AdminCampaignController {

    private final CampaignService campaignService;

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
    @PostMapping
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
     * status, campaignName, startDateFrom, endDateUntil
     *
     * Pagination: page, size, sort
     */
    @GetMapping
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
    @GetMapping("/{campaignCode}")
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
    @PutMapping("/{campaignCode}")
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
    @PostMapping("/{campaignCode}/activate")
    public ResponseEntity<CampaignResponse> activateCampaign(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received to activate campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.activateCampaign(campaignCode);

        log.info("Campaign activated successfully. campaignCode={}", campaignCode);

        return ResponseEntity.ok(response);
    }

    /*
     * Deactivate an ACTIVE campaign.
     *
     * POST /api/v1/admin/campaigns/{campaignCode}/deactivate
     */
    @PostMapping("/{campaignCode}/deactivate")
    public ResponseEntity<CampaignResponse> deactivateCampaign(
            @PathVariable @NotBlank String campaignCode) {

        log.info(
                "REST request received to deactivate campaign. campaignCode={}",
                campaignCode
        );

        CampaignResponse response =
                campaignService.deactivateCampaign(campaignCode);

        log.info("Campaign deactivated successfully. campaignCode={}", campaignCode);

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
    @PostMapping("/{campaignCode}/clone")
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
}
