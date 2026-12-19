package com.flashcampaign.catalog.campaign.controller;

import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PublicCampaignController.class)
class PublicCampaignControllerTest {

    @Autowired
    private MockMvc mvc;
    @MockitoBean
    private CampaignService service;

    @Test
    void getActiveCampaignsReturnsPagedActiveCampaigns() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - public active campaign listing
        // ARRANGE
        CampaignResponse campaign = CampaignResponse.builder().campaignCode("C1")
                .status(CampaignStatus.ACTIVE).build();
        when(service.getActiveCampaigns(any()))
                .thenReturn(new PageImpl<>(List.of(campaign), PageRequest.of(0, 20), 1));

        // ACT
        var result = mvc.perform(get("/api/v1/campaigns/active")
                .param("page", "0").param("size", "20"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].campaignCode").value("C1"))
                .andExpect(jsonPath("$.content[0].status").value("ACTIVE"))
                .andExpect(jsonPath("$.totalElements").value(1));
        // VERIFY
        verify(service).getActiveCampaigns(any());
    }

    @Test
    void getPublicCampaignReturns200AndDelegatesCampaignCode() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - public campaign details
        // ARRANGE
        when(service.getPublicCampaign("C1"))
                .thenReturn(CampaignResponse.builder().campaignCode("C1")
                        .status(CampaignStatus.ACTIVE).build());

        // ACT
        var result = mvc.perform(get("/api/v1/campaigns/C1"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.campaignCode").value("C1"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        // VERIFY
        verify(service).getPublicCampaign("C1");
    }
}