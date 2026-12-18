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
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class CampaignMapperTest {

    private final CampaignMapper mapper = new CampaignMapper();

    @Test
    void toEntityMapsEveryCreateFieldAndDefaultsStatusToDraft() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("CMP-100");
        request.setCampaignName("Summer campaign");
        request.setPromoCode("SUMMER20");
        request.setDescription("Summer discount");
        request.setStartAt(LocalDateTime.of(2027, 1, 1, 0, 0));
        request.setEndAt(LocalDateTime.of(2027, 1, 31, 23, 59));

        Offer offer = Offer.builder().offerCode("OFF-12").offerName("Summer offer").build();
        ReflectionTestUtils.setField(offer, "id", 12L);
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(3L)
                .offerType(OfferType.PERCENTAGE).discountValue(new BigDecimal("20"))
                .currency("INR").minimumCartValue(new BigDecimal("1000"))
                .maximumDiscountAmount(new BigDecimal("500")).build();

        // ACT
        Campaign campaign = mapper.toEntity(request, version);

        // ASSERT
        assertAll(
                () -> assertEquals("CMP-100", campaign.getCampaignCode()),
                () -> assertEquals("Summer campaign", campaign.getCampaignName()),
                () -> assertEquals("SUMMER20", campaign.getPromoCode()),
                () -> assertEquals("Summer discount", campaign.getDescription()),
                () -> assertEquals(request.getStartAt(), campaign.getStartAt()),
                () -> assertEquals(request.getEndAt(), campaign.getEndAt()),
                () -> assertSame(version, campaign.getOfferVersion()),
                () -> assertEquals(CampaignStatus.DRAFT, campaign.getStatus())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void toResponseMapsCampaignAndNestedOfferVersionFields() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-12").offerName("Summer offer").build();
        ReflectionTestUtils.setField(offer, "id", 12L);
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(3L)
                .offerType(OfferType.PERCENTAGE).discountValue(new BigDecimal("20"))
                .currency("INR").minimumCartValue(new BigDecimal("1000"))
                .maximumDiscountAmount(new BigDecimal("500")).build();
        Campaign campaign = Campaign.builder().campaignCode("CMP-100")
                .campaignName("Summer campaign").promoCode("SUMMER20").description("desc")
                .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 1, 31, 23, 59)).status(CampaignStatus.ACTIVE)
                .version(4L).offerVersion(version).build();
        ReflectionTestUtils.setField(campaign, "id", 101L);

        // ACT
        CampaignResponse response = mapper.toResponse(campaign);

        // ASSERT
        assertAll(
                () -> assertEquals(101L, response.getId()),
                () -> assertEquals("CMP-100", response.getCampaignCode()),
                () -> assertEquals(CampaignStatus.ACTIVE, response.getStatus()),
                () -> assertEquals(4L, response.getVersion()),
                () -> assertEquals(12L, response.getOfferId()),
                () -> assertEquals("OFF-12", response.getOfferCode()),
                () -> assertEquals("Summer offer", response.getOfferName()),
                () -> assertEquals(3L, response.getOfferVersionNumber()),
                () -> assertEquals(OfferType.PERCENTAGE, response.getOfferType()),
                () -> assertEquals(new BigDecimal("20"), response.getDiscountValue()),
                () -> assertEquals("INR", response.getCurrency()),
                () -> assertEquals(new BigDecimal("1000"), response.getMinimumCartValue()),
                () -> assertEquals(new BigDecimal("500"), response.getMaximumDiscountAmount())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void toPromotionDetailsResponseMapsOnlyInternalPromotionContractFields() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-12").build();
        ReflectionTestUtils.setField(offer, "id", 12L);
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(3L)
                .offerType(OfferType.FLAT).discountValue(new BigDecimal("100"))
                .currency("INR").minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("100")).build();
        Campaign campaign = Campaign.builder().campaignCode("CMP-100")
                .promoCode("SAVE100").status(CampaignStatus.ACTIVE).version(2L)
                .startAt(LocalDateTime.of(2027, 1, 1, 0, 0))
                .endAt(LocalDateTime.of(2027, 1, 31, 23, 59)).offerVersion(version).build();
        ReflectionTestUtils.setField(campaign, "id", 101L);

        // ACT
        CampaignPromotionDetailsResponse response = mapper.toPromotionDetailsResponse(campaign);

        // ASSERT
        assertAll(
                () -> assertEquals(101L, response.getCampaignId()),
                () -> assertEquals("CMP-100", response.getCampaignCode()),
                () -> assertEquals("SAVE100", response.getPromoCode()),
                () -> assertEquals(CampaignStatus.ACTIVE, response.getStatus()),
                () -> assertEquals(2L, response.getCampaignVersion()),
                () -> assertEquals(12L, response.getOfferId()),
                () -> assertEquals("OFF-12", response.getOfferCode()),
                () -> assertEquals(3L, response.getOfferVersionNumber()),
                () -> assertEquals(OfferType.FLAT, response.getOfferType()),
                () -> assertEquals(new BigDecimal("100"), response.getDiscountValue()),
                () -> assertEquals("INR", response.getCurrency())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void updateEntityChangesEditableFieldsWithoutChangingCampaignIdentityOrStatus() {
        // TEST TYPE: UPDATE MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-12").build();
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

        // ACT
        mapper.updateEntity(request, campaign, newVersion);

        // ASSERT
        assertAll(
                () -> assertEquals("CMP-100", campaign.getCampaignCode()),
                () -> assertEquals("Updated", campaign.getCampaignName()),
                () -> assertEquals("NEW", campaign.getPromoCode()),
                () -> assertEquals("updated description", campaign.getDescription()),
                () -> assertEquals(request.getStartAt(), campaign.getStartAt()),
                () -> assertEquals(request.getEndAt(), campaign.getEndAt()),
                () -> assertSame(newVersion, campaign.getOfferVersion()),
                () -> assertEquals(CampaignStatus.ACTIVE, campaign.getStatus())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }
}