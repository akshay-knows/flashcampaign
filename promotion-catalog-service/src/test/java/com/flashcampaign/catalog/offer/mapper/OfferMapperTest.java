package com.flashcampaign.catalog.offer.mapper;

import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OfferMapperTest {

    private final OfferMapper mapper = new OfferMapper();

    @Test
    void mapToEntityMapsOfferCodeNameAndDescription() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("OFF-20");
        request.setOfferName("Twenty percent");
        request.setDescription("20 percent off");

        // ACT
        Offer offer = mapper.mapToEntity(request);

        // ASSERT
        assertAll(
                () -> assertEquals("OFF-20", offer.getOfferCode()),
                () -> assertEquals("Twenty percent", offer.getOfferName()),
                () -> assertEquals("20 percent off", offer.getDescription()),
                () -> assertEquals(OfferStatus.DRAFT, offer.getStatus())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void mapToVersionEntityMapsAllImmutableTermsAndParentOffer() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-20").build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("1000"));
        request.setMaximumDiscountAmount(new BigDecimal("500"));

        // ACT
        OfferVersion version = mapper.mapToVersionEntity(request, offer, 4L);

        // ASSERT
        assertAll(
                () -> assertSame(offer, version.getOffer()),
                () -> assertEquals(4L, version.getVersionNumber()),
                () -> assertEquals(OfferType.PERCENTAGE, version.getOfferType()),
                () -> assertEquals(new BigDecimal("20"), version.getDiscountValue()),
                () -> assertEquals("INR", version.getCurrency()),
                () -> assertEquals(new BigDecimal("1000"), version.getMinimumCartValue()),
                () -> assertEquals(new BigDecimal("500"), version.getMaximumDiscountAmount())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void mapToResponseMapsOfferAndLatestVersionNumber() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-20").offerName("Twenty percent")
                .description("desc").status(OfferStatus.ACTIVE).build();
        ReflectionTestUtils.setField(offer, "id", 10L);

        // ACT
        OfferResponse response = mapper.mapToResponse(offer, 4L);

        // ASSERT
        assertAll(
                () -> assertEquals(10L, response.getId()),
                () -> assertEquals("OFF-20", response.getOfferCode()),
                () -> assertEquals("Twenty percent", response.getOfferName()),
                () -> assertEquals("desc", response.getDescription()),
                () -> assertEquals(OfferStatus.ACTIVE, response.getStatus()),
                () -> assertEquals(4L, response.getLatestVersionNumber())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void mapToVersionResponseMapsVersionAndParentOfferDetails() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        Offer offer = Offer.builder().offerCode("OFF-20").build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion version = OfferVersion.builder().offer(offer).versionNumber(4L)
                .offerType(OfferType.FLAT).discountValue(new BigDecimal("150"))
                .currency("INR").minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("150")).build();
        ReflectionTestUtils.setField(version, "id", 22L);

        // ACT
        OfferVersionResponse response = mapper.mapToVersionResponse(version);

        // ASSERT
        assertAll(
                () -> assertEquals(22L, response.getId()),
                () -> assertEquals(10L, response.getOfferId()),
                () -> assertEquals("OFF-20", response.getOfferCode()),
                () -> assertEquals(4L, response.getVersionNumber()),
                () -> assertEquals(OfferType.FLAT, response.getOfferType()),
                () -> assertEquals(new BigDecimal("150"), response.getDiscountValue()),
                () -> assertEquals("INR", response.getCurrency())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }
}