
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

    // ============================================================
    // MAP CREATE REQUEST TO CAMPAIGN ENTITY
    // ============================================================

    public Campaign toEntity(
            CreateCampaignRequest request,
            OfferVersion offerVersion) {

        log.debug(
                "Mapping CreateCampaignRequest to Campaign entity. campaignCode={}, offerVersion={}",
                request.getCampaignCode(),
                offerVersion.getVersionNumber()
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

    // ============================================================
    // MAP CAMPAIGN ENTITY TO CAMPAIGN RESPONSE
    // ============================================================

    public CampaignResponse toResponse(Campaign campaign) {

        OfferVersion offerVersion = campaign.getOfferVersion();
        Offer offer = offerVersion.getOffer();

        log.debug(
                "Mapping Campaign entity to CampaignResponse. campaignId={}, campaignCode={}",
                campaign.getId(),
                campaign.getCampaignCode()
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

                // Offer details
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

    // ============================================================
    // MAP CAMPAIGN TO PROMOTION DETAILS RESPONSE
    // Used by Promotion Redemption Service
    // ============================================================

    public CampaignPromotionDetailsResponse toPromotionDetailsResponse(
            Campaign campaign) {

        OfferVersion offerVersion = campaign.getOfferVersion();
        Offer offer = offerVersion.getOffer();

        log.debug(
                "Mapping Campaign to PromotionDetailsResponse. campaignCode={}, offerCode={}, offerVersion={}",
                campaign.getCampaignCode(),
                offer.getOfferCode(),
                offerVersion.getVersionNumber()
        );

        CampaignPromotionDetailsResponse response =
                CampaignPromotionDetailsResponse.builder()
                        .campaignId(campaign.getId())
                        .campaignCode(campaign.getCampaignCode())
                        .campaignName(campaign.getCampaignName())
                        .promoCode(campaign.getPromoCode())
                        .status(campaign.getStatus())

                        .startAt(campaign.getStartAt())
                        .endAt(campaign.getEndAt())
                        .campaignVersion(campaign.getVersion())

                        // Offer identification
                        .offerId(offer.getId())
                        .offerCode(offer.getOfferCode())
                        .offerVersionNumber(offerVersion.getVersionNumber())

                        // Immutable discount terms
                        .offerType(offerVersion.getOfferType())
                        .discountValue(offerVersion.getDiscountValue())
                        .currency(offerVersion.getCurrency())
                        .minimumCartValue(offerVersion.getMinimumCartValue())
                        .maximumDiscountAmount(
                                offerVersion.getMaximumDiscountAmount()
                        )
                        .build();

        log.debug(
                "PromotionDetailsResponse mapped successfully. campaignId={}, offerVersion={}",
                response.getCampaignId(),
                response.getOfferVersionNumber()
        );

        return response;
    }

    // ============================================================
    // UPDATE EXISTING CAMPAIGN ENTITY
    // ============================================================

    public void updateEntity(
            UpdateCampaignRequest request,
            Campaign campaign,
            OfferVersion offerVersion) {

        log.debug(
                "Updating Campaign entity. campaignId={}, campaignCode={}",
                campaign.getId(),
                campaign.getCampaignCode()
        );

        campaign.setCampaignName(request.getCampaignName());
        campaign.setPromoCode(request.getPromoCode());
        campaign.setDescription(request.getDescription());
        campaign.setStartAt(request.getStartAt());
        campaign.setEndAt(request.getEndAt());
        campaign.setOfferVersion(offerVersion);

        log.debug(
                "Campaign entity updated successfully. campaignId={}",
                campaign.getId()
        );
    }
}
