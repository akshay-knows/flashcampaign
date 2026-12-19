package com.flashcampaign.redemption.integration.catalog.client;

import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignResponse;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/*
 * No fixed URL is supplied intentionally.
 * OpenFeign resolves promotion-catalog-service through Eureka and
 * Spring Cloud LoadBalancer chooses a healthy registered instance.
 */
@FeignClient(name = "promotion-catalog-service")
public interface PromotionCatalogClient {

    @GetMapping("/api/v1/internal/promotions/{promoCode}")
    PromotionDetailsResponse getPromotionDetails(
            @PathVariable("promoCode") String promoCode
    );

    @GetMapping("/api/v1/admin/campaigns/{campaignCode}")
    CatalogCampaignResponse getCampaignByCode(
            @PathVariable("campaignCode") String campaignCode
    );
}
