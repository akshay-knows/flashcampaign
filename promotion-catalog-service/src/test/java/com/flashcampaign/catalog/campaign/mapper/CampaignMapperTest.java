package com.flashcampaign.catalog.campaign.mapper;

import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.entity.Campaign;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CampaignMapperTest {

    private final CampaignMapper mapper = new CampaignMapper();

    @Test
    void toEntity_mapsCreateRequestAndDefaultsCampaignToDraft() {
        // Arrange
        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("CMP-100");
        request.setCampaignName("Summer campaign");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer discount");
        request.setStartAt(LocalDateTime.of(2027, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2027, 1, 31, 23, 59));
        Offer offer = Offer.builder().id(12L).offerCode("OFF-12").offerName("Summer offer").build();
        OfferVersion version = OfferVersion.builder().id(25L).offer(offer).versionNumber(3L)
                .offerType(OfferType.PERCENTAGE).discountValue(new BigDecimal("20"))
                .currency("INR").minimumCartValue(new BigDecimal("1000"))
                .maximumDiscountAmount(new BigDecimal("500")).build();

        // Act
        Campaign campaign = mapper.toEntity(request, version);

        // Assert
        assertEquals("CMP-100", campaign.getCampaignCode());
        assertEquals("Summer campaign", campaign.getCampaignName());
        assertEquals("SUMMER20", campaign.getPromoCode());
        assertEquals(version, campaign.getOfferVersion());
        assertEquals(CampaignStatus.DRAFT, campaign.getStatus());
    }

    @Test
    void toResponse_mapsCampaignAndOfferVersionFields() {
        // Arrange
        Offer offer = Offer.builder().id(12L).offerCode("OFF-12").offerName("Summer offer").build();
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(3L)
                .offerType(OfferType.PERCENTAGE).discountValue(new BigDecimal("20"))
                .currency("INR").minimumCartValue(new BigDecimal("1000"))
                .maximumDiscountAmount(new BigDecimal("500")).build();
        Campaign campaign = Campaign.builder().id(101L).campaignCode("CMP-100")
                .campaignName("Summer campaign").promoCode("SUMMER20").description("desc")
                .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 1, 31, 23, 59)).status(CampaignStatus.ACTIVE)
                .version(4L).offerVersion(version).build();

        // Act
        CampaignResponse response = mapper.toResponse(campaign);

        // Assert
        assertEquals(101L, response.getId());
        assertEquals("CMP-100", response.getCampaignCode());
        assertEquals(CampaignStatus.ACTIVE, response.getStatus());
        assertEquals(12L, response.getOfferId());
        assertEquals("OFF-12", response.getOfferCode());
        assertEquals(3L, response.getOfferVersionNumber());
        assertEquals(new BigDecimal("20"), response.getDiscountValue());
        assertEquals("INR", response.getCurrency());
    }

    @Test
    void toPromotionDetailsResponseMapsImmutablePromotionTerms() {
        // Arrange
        Offer offer = Offer.builder().id(12L).offerCode("OFF-12").build();
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(3L)
                .offerType(OfferType.FLAT).discountValue(new BigDecimal("100"))
                .currency("INR").minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("100")).build();
        Campaign campaign = Campaign.builder().id(101L).campaignCode("CMP-100")
                .promoCode("SAVE100").status(CampaignStatus.ACTIVE).version(2L)
                .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 1, 31, 23, 59)).offerVersion(version).build();

        // Act
        CampaignPromotionDetailsResponse response = mapper.toPromotionDetailsResponse(campaign);

        // Assert
        assertEquals(101L, response.getCampaignId());
        assertEquals("CMP-100", response.getCampaignCode());
        assertEquals("SAVE100", response.getPromoCode());
        assertEquals(2L, response.getCampaignVersion());
        assertEquals(3L, response.getOfferVersionNumber());
        assertEquals(OfferType.FLAT, response.getOfferType());
        assertEquals(new BigDecimal("100"), response.getDiscountValue());
    }

    @Test
    void updateEntityUpdatesEditableFieldsAndKeepsCampaignStatusAndCode() {
        // Arrange
        Offer offer = Offer.builder().id(12L).offerCode("OFF-12").build();
        OfferVersion oldVersion = OfferVersion.builder().offer(offer).versionNumber(1L).build();
        OfferVersion newVersion = OfferVersion.builder().offer(offer).versionNumber(2L).build();
        Campaign campaign = Campaign.builder().campaignCode("CMP-100").campaignName("Old")
                .promoCode("OLD").status(CampaignStatus.ACTIVE).offerVersion(oldVersion).build();
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setCampaignName("Updated");
        request.setPromoCode("NEW");
        request.setDescription("updated description");
        request.setStartAt(LocalDateTime.of(2027, 2, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2027, 2, 28, 23, 59));

        // Act
        mapper.updateEntity(request, campaign, newVersion);

        // Assert
        assertEquals("CMP-100", campaign.getCampaignCode());
        assertEquals("Updated", campaign.getCampaignName());
        assertEquals("NEW", campaign.getPromoCode());
        assertEquals("updated description", campaign.getDescription());
        assertEquals(newVersion, campaign.getOfferVersion());
        assertEquals(CampaignStatus.ACTIVE, campaign.getStatus());
    }
}