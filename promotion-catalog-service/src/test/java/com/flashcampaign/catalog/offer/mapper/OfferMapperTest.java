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

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class OfferMapperTest {

    private final OfferMapper mapper = new OfferMapper();

    @Test
    void mapToEntityMapsCreateOfferRequest() {
        // Arrange
        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("OFF-20");
        request.setOfferName("Twenty percent");
        request.setDescription("20 percent off");

        // Act
        Offer offer = mapper.mapToEntity(request);

        // Assert
        assertEquals("OFF-20", offer.getOfferCode());
        assertEquals("Twenty percent", offer.getOfferName());
        assertEquals("20 percent off", offer.getDescription());
    }

    @Test
    void mapToVersionEntityMapsTermsAndOfferRelationship() {
        // Arrange
        Offer offer = Offer.builder().id(10L).offerCode("OFF-20").build();
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("1000"));
        request.setMaximumDiscountAmount(new BigDecimal("500"));

        // Act
        OfferVersion version = mapper.mapToVersionEntity(request, offer, 4L);

        // Assert
        assertEquals(offer, version.getOffer());
        assertEquals(4L, version.getVersionNumber());
        assertEquals(OfferType.PERCENTAGE, version.getOfferType());
        assertEquals(new BigDecimal("20"), version.getDiscountValue());
        assertEquals("INR", version.getCurrency());
        assertEquals(new BigDecimal("1000"), version.getMinimumCartValue());
        assertEquals(new BigDecimal("500"), version.getMaximumDiscountAmount());
    }

    @Test
    void mapToResponseMapsOfferAndLatestVersionNumber() {
        // Arrange
        Offer offer = Offer.builder().id(10L).offerCode("OFF-20").offerName("Twenty percent")
                .description("desc").status(OfferStatus.ACTIVE).build();

        // Act
        OfferResponse response = mapper.mapToResponse(offer, 4L);

        // Assert
        assertEquals(10L, response.getId());
        assertEquals("OFF-20", response.getOfferCode());
        assertEquals("Twenty percent", response.getOfferName());
        assertEquals(OfferStatus.ACTIVE, response.getStatus());
        assertEquals(4L, response.getLatestVersionNumber());
    }

    @Test
    void mapToVersionResponseMapsVersionAndParentOfferDetails() {
        // Arrange
        Offer offer = Offer.builder().id(10L).offerCode("OFF-20").build();
        OfferVersion version = OfferVersion.builder().id(22L).offer(offer).versionNumber(4L)
                .offerType(OfferType.FLAT).discountValue(new BigDecimal("150"))
                .currency("INR").minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("150")).build();

        // Act
        OfferVersionResponse response = mapper.mapToVersionResponse(version);

        // Assert
        assertEquals(22L, response.getId());
        assertEquals(10L, response.getOfferId());
        assertEquals("OFF-20", response.getOfferCode());
        assertEquals(4L, response.getVersionNumber());
        assertEquals(OfferType.FLAT, response.getOfferType());
        assertEquals(new BigDecimal("150"), response.getDiscountValue());
    }
}