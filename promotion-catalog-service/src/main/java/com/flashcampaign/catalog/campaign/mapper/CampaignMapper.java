package com.flashcampaign.catalog.campaign.mapper;

import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CampaignMapper {

    public Campaign toEntity(
            CreateCampaignRequest request,
            OfferVersion offerVersion
    ) {
        log.debug(
                "Mapping CreateCampaignRequest to Campaign entity. CampaignCode: {}",
                request.getCampaignCode()
        );

        return Campaign.builder()
                .campaignCode(request.getCampaignCode())
                .campaignName(request.getCampaignName())
                .promoCode(request.getPromoCode())
                .description(request.getDescription())
                .startAt(request.getStartAt())
                .endAt(request.getEndAt())
                .offerVersion(offerVersion)
                .status(CampaignStatus.DRAFT)
                .build();
    }

    public CampaignResponse toResponse(Campaign campaign) {
        OfferVersion offerVersion = campaign.getOfferVersion();
        Offer offer = offerVersion.getOffer();

        log.debug(
                "Mapping Campaign entity to CampaignResponse. CampaignId: {}",
                campaign.getId()
        );

        return CampaignResponse.builder()
                .id(campaign.getId())
                .campaignCode(campaign.getCampaignCode())
                .campaignName(campaign.getCampaignName())
                .promoCode(campaign.getPromoCode())
                .description(campaign.getDescription())
                .startAt(campaign.getStartAt())
                .endAt(campaign.getEndAt())
                .status(campaign.getStatus())
                .version(campaign.getVersion())
                .offerId(offer.getId())
                .offerCode(offer.getOfferCode())
                .offerName(offer.getOfferName())
                .offerVersionNumber(offerVersion.getVersionNumber())
                .offerType(offerVersion.getOfferType())
                .discountValue(offerVersion.getDiscountValue())
                .currency(offerVersion.getCurrency())
                .minimumCartValue(offerVersion.getMinimumCartValue())
                .maximumDiscountAmount(offerVersion.getMaximumDiscountAmount())
                .createdAt(campaign.getCreatedAt())
                .updatedAt(campaign.getUpdatedAt())
                .build();
    }

    public CampaignPromotionDetailsResponse toPromotionDetailsResponse(Campaign campaign) {
        OfferVersion offerVersion = campaign.getOfferVersion();
        Offer offer = offerVersion.getOffer();

        return CampaignPromotionDetailsResponse.builder()
                .campaignId(campaign.getId())
                .campaignCode(campaign.getCampaignCode())
                .promoCode(campaign.getPromoCode())
                .status(campaign.getStatus())
                .startAt(campaign.getStartAt())
                .endAt(campaign.getEndAt())
                .campaignVersion(campaign.getVersion())
                .offerId(offer.getId())
                .offerCode(offer.getOfferCode())
                .offerVersionNumber(offerVersion.getVersionNumber())
                .build();
    }

    public void updateEntity(
            UpdateCampaignRequest request,
            Campaign campaign,
            OfferVersion offerVersion
    ) {
        log.debug("Updating Campaign entity. CampaignId: {}", campaign.getId());

        campaign.setCampaignName(request.getCampaignName());
        campaign.setPromoCode(request.getPromoCode());
        campaign.setDescription(request.getDescription());
        campaign.setStartAt(request.getStartAt());
        campaign.setEndAt(request.getEndAt());
        campaign.setOfferVersion(offerVersion);
    }
}
