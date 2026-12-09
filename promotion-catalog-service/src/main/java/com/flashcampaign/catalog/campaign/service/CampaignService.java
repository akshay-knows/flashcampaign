package com.flashcampaign.catalog.campaign.service;

import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CampaignService {

    // Admin operations

    CampaignResponse createCampaign(CreateCampaignRequest request);

    Page<CampaignResponse> getAllCampaigns(
            CampaignFilterRequest filters,
            Pageable pageable
    );

    CampaignResponse getCampaignByCode(String campaignCode);

    CampaignResponse updateCampaign(
            String campaignCode,
            UpdateCampaignRequest request
    );

    CampaignResponse activateCampaign(String campaignCode);

    CampaignResponse deactivateCampaign(String campaignCode);

    CampaignResponse cloneCampaign(
            String campaignCode,
            CloneCampaignRequest request
    );

    // Customer-facing operations

    Page<CampaignResponse> getActiveCampaigns(Pageable pageable);

    CampaignResponse getPublicCampaign(String campaignCode);

    // Internal operation used by the Redemption Service

    CampaignPromotionDetailsResponse getPromotionDetailsByPromoCode(String promoCode);
}
