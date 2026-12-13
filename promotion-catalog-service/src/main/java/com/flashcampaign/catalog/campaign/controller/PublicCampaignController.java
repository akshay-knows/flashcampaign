package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Validated
@RestController
@RequiredArgsConstructor
@Slf4j
@RequestMapping("/api/v1/campaigns")
public class PublicCampaignController {

    private final CampaignService campaignService;

    /*
     * Retrieve currently available campaigns.
     *
     * GET /api/v1/campaigns/active?page=0&size=20
     *
     * Only ACTIVE campaigns within their configured date range
     * are returned.
     */
    @GetMapping("/active")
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
    @GetMapping("/{campaignCode}")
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
}
