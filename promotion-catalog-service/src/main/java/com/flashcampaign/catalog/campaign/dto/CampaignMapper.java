
package com.flashcampaign.catalog.campaign.dto;

import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;

import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CampaignMapper {

    // Create request DTO -> Campaign entity
    public Campaign toEntity(CreateCampaignRequest request) {

        log.debug("Mapping CreateCampaignRequest to Campaign entity. CampaignCode: {}",
                request.getCampaignCode());

        return Campaign.builder()
                .campaignCode(request.getCampaignCode())
                .campaignName(request.getCampaignName())
                .promoCode(request.getPromoCode())
                .description(request.getDescription())
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .maxEntries(request.getMaxEntries())
                .maxEntriesPerCustomer(request.getMaxEntriesPerCustomer())
                .status(CampaignStatus.DRAFT)
                .build();
    }

    // Campaign entity -> Response DTO
    public CampaignResponse toResponse(Campaign campaign) {

        log.debug("Mapping Campaign entity to CampaignResponse. CampaignId: {}",
                campaign.getId());

        return CampaignResponse.builder()
                .id(campaign.getId())
                .version(campaign.getVersion())
                .campaignCode(campaign.getCampaignCode())
                .campaignName(campaign.getCampaignName())
                .promoCode(campaign.getPromoCode())
                .description(campaign.getDescription())
                .startAt(campaign.getStartAt())
                .endAt(campaign.getEndAt())
                .maxEntries(campaign.getMaxEntries())
                .maxEntriesPerCustomer(campaign.getMaxEntriesPerCustomer())
                .status(campaign.getStatus())
                .createdAt(campaign.getCreatedAt())
                .updatedAt(campaign.getUpdatedAt())
                .build();
    }

    // Update existing Campaign entity
    public void updateEntity(UpdateCampaignRequest request, Campaign campaign) {

        log.debug("Updating Campaign entity. CampaignId: {}",
                campaign.getId());

        campaign.setCampaignName(request.getCampaignName());
        campaign.setPromoCode(request.getPromoCode());
        campaign.setDescription(request.getDescription());
        campaign.setStartAt(request.getStartAt());
        campaign.setEndAt(request.getEndAt());
        campaign.setMaxEntries(request.getMaxEntries());
        campaign.setMaxEntriesPerCustomer(request.getMaxEntriesPerCustomer());
    }
}
