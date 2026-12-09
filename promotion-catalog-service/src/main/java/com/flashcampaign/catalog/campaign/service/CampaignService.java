
package com.flashcampaign.catalog.campaign.service;

import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;

import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignSubmissionRulesResponse;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface CampaignService {

    // Admin APIs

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


    // Customer APIs

    Page<CampaignResponse> getActiveCampaigns(Pageable pageable);

    CampaignResponse getPublicCampaign(String campaignCode);


    // Internal API

    CampaignSubmissionRulesResponse getSubmissionRules(Long campaignId);

}
