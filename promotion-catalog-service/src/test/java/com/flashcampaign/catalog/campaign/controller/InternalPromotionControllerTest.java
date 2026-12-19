package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.response.CampaignPromotionDetailsResponse;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(InternalPromotionController.class)
class InternalPromotionControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CampaignService service;

    @Test
    void getPromotionDetailsReturns200AndDelegatesPromoCode() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - internal Catalog-to-Redemption contract
        // ARRANGE
        when(service.getPromotionDetailsByPromoCode("SUMMER20"))
                .thenReturn(CampaignPromotionDetailsResponse.builder()
                        .campaignCode("CMP-SUMMER").promoCode("SUMMER20").build());

        // ACT
        var result = mvc.perform(get("/api/v1/internal/promotions/SUMMER20"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.campaignCode").value("CMP-SUMMER"))
                .andExpect(jsonPath("$.promoCode").value("SUMMER20"));
        // VERIFY
        verify(service).getPromotionDetailsByPromoCode("SUMMER20");
    }
}