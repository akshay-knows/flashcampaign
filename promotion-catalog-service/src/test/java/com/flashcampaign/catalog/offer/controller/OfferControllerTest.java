package com.flashcampaign.catalog.offer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import com.flashcampaign.catalog.offer.service.OfferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(OfferController.class)
class OfferControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private OfferService service;

    @Test
    void createOfferReturns201AndMappedOffer() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - create offer with initial version
        // ARRANGE
        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("OFF-1"); request.setOfferName("Summer offer");
        request.setDescription("Summer discount");
        OfferTermsRequest terms = new OfferTermsRequest();
        terms.setOfferType(OfferType.PERCENTAGE); terms.setDiscountValue(new BigDecimal("20"));
        terms.setCurrency("INR"); terms.setMinimumCartValue(new BigDecimal("500"));
        terms.setMaximumDiscountAmount(new BigDecimal("300"));
        request.setInitialVersion(terms);
        when(service.createOffer(any(CreateOfferRequest.class)))
                .thenReturn(OfferResponse.builder().id(1L).offerCode("OFF-1")
                        .status(OfferStatus.DRAFT).latestVersionNumber(1L).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/offers")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.offerCode").value("OFF-1"))
                .andExpect(jsonPath("$.latestVersionNumber").value(1));
        // VERIFY
        verify(service).createOffer(any(CreateOfferRequest.class));
    }

    @Test
    void createOfferRejectsInvalidNestedOfferTermsBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - nested request validation
        // ARRANGE
        String invalidJson = """
                {"offerCode":"OFF-1","offerName":"Summer offer",
                 "initialVersion":{"offerType":"PERCENTAGE","discountValue":0,
                 "currency":"inr","minimumCartValue":-1}}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/admin/offers")
                .contentType(MediaType.APPLICATION_JSON).content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void getAllOffersReturnsList() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - list offers
        // ARRANGE
        when(service.getAllOffers()).thenReturn(List.of(
                OfferResponse.builder().id(1L).offerCode("OFF-1").build(),
                OfferResponse.builder().id(2L).offerCode("OFF-2").build()));

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].offerCode").value("OFF-1"))
                .andExpect(jsonPath("$[1].offerCode").value("OFF-2"));
        // VERIFY
        verify(service).getAllOffers();
    }

    @Test
    void getOfferByIdReturns200() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - read offer by ID
        // ARRANGE
        when(service.getOfferById(1L))
                .thenReturn(OfferResponse.builder().id(1L).offerCode("OFF-1").build());

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers/1"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.offerCode").value("OFF-1"));
        // VERIFY
        verify(service).getOfferById(1L);
    }

    @Test
    void getOfferByIdRejectsNonPositiveIdentifierBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - @Positive path variable
        // ARRANGE
        // No service stubbing: request validation should reject zero.

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers/0"));

        // ASSERT
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("offerId")));
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void getOfferByCodeReturns200() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - read offer by business code
        // ARRANGE
        when(service.getOfferByCode("OFF-1"))
                .thenReturn(OfferResponse.builder().offerCode("OFF-1").build());

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers/code/OFF-1"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.offerCode").value("OFF-1"));
        // VERIFY
        verify(service).getOfferByCode("OFF-1");
    }

    @Test
    void getOfferVersionsReturnsVersionHistory() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - version history
        // ARRANGE
        when(service.getOfferVersions(1L)).thenReturn(List.of(
                OfferVersionResponse.builder().offerId(1L).versionNumber(2L).build(),
                OfferVersionResponse.builder().offerId(1L).versionNumber(1L).build()));

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers/1/versions"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].versionNumber").value(2))
                .andExpect(jsonPath("$[1].versionNumber").value(1));
        // VERIFY
        verify(service).getOfferVersions(1L);
    }

    @Test
    void getOfferVersionReturnsOneSpecificVersion() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - read one version
        // ARRANGE
        when(service.getOfferVersion(1L, 2L))
                .thenReturn(OfferVersionResponse.builder().offerId(1L)
                        .offerCode("OFF-1").versionNumber(2L).build());

        // ACT
        var result = mvc.perform(get("/api/v1/admin/offers/1/versions/2"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.offerCode").value("OFF-1"))
                .andExpect(jsonPath("$.versionNumber").value(2));
        // VERIFY
        verify(service).getOfferVersion(1L, 2L);
    }

    @Test
    void createOfferVersionReturns201() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - create immutable offer version
        // ARRANGE
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.FLAT); request.setDiscountValue(new BigDecimal("100"));
        request.setCurrency("INR"); request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("100"));
        when(service.createOfferVersion(eq(1L), any(OfferTermsRequest.class)))
                .thenReturn(OfferVersionResponse.builder().offerId(1L).versionNumber(2L)
                        .offerType(OfferType.FLAT).discountValue(new BigDecimal("100")).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/offers/1/versions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.versionNumber").value(2))
                .andExpect(jsonPath("$.offerType").value("FLAT"));
        // VERIFY
        verify(service).createOfferVersion(eq(1L), any(OfferTermsRequest.class));
    }

    @Test
    void activateOfferReturns200() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - activate offer
        // ARRANGE
        when(service.activateOffer(1L))
                .thenReturn(OfferResponse.builder().id(1L).status(OfferStatus.ACTIVE).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/offers/1/activate"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        // VERIFY
        verify(service).activateOffer(1L);
    }

    @Test
    void deactivateOfferReturns200() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - deactivate offer
        // ARRANGE
        when(service.deactivateOffer(1L))
                .thenReturn(OfferResponse.builder().id(1L).status(OfferStatus.INACTIVE).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/offers/1/deactivate"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE"));
        // VERIFY
        verify(service).deactivateOffer(1L);
    }
}