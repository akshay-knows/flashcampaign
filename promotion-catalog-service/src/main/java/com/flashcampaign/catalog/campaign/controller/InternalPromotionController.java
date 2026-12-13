package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@Slf4j
@Validated
@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/internal/promotions")
public class InternalPromotionController {

    private final CampaignService campaignService;

    /*
     * Retrieve promotion details using a promo code.
     *
     * GET /api/v1/internal/promotions/{promoCode}
     *
     * Used by the Promotion Redemption Service to retrieve
     * campaign and associated offer information.
     *
     * This endpoint is intended for service-to-service communication.
     * Authentication and authorization must be enforced separately.
     */
    @GetMapping("/{promoCode}")
    public ResponseEntity<CampaignPromotionDetailsResponse>
    getPromotionDetailsByPromoCode(
            @PathVariable @NotBlank String promoCode) {

        log.info(
                "Internal REST request received to retrieve promotion details. promoCode={}",
                promoCode
        );

        CampaignPromotionDetailsResponse response =
                campaignService.getPromotionDetailsByPromoCode(promoCode);

        log.info(
                "Promotion details retrieved successfully for internal request. promoCode={}",
                promoCode
        );

        return ResponseEntity.ok(response);
    }
}
