package com.flashcampaign.catalog.campaign.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.catalog.campaign.dto.request.CampaignFilterRequest;
import com.flashcampaign.catalog.campaign.dto.request.CloneCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.CreateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.request.UpdateCampaignRequest;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.time.LocalDateTime;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminCampaignController.class)
class AdminCampaignControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private CampaignService service;

    @Test
    void createCampaignReturns201AndMappedResponse() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - create campaign
        // ARRANGE
        CreateCampaignRequest request = new CreateCampaignRequest();
        request.setCampaignCode("SUMMER27");
        request.setCampaignName("Summer Sale");
        request.setPromoCode("SUMMER20");
        request.setStartAt(LocalDateTime.parse("2027-01-01T00:00:00"));
        request.setEndAt(LocalDateTime.parse("2027-01-31T23:59:59"));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        when(service.createCampaign(any(CreateCampaignRequest.class)))
                .thenReturn(CampaignResponse.builder().id(101L).campaignCode("SUMMER27")
                        .campaignName("Summer Sale").promoCode("SUMMER20")
                        .status(CampaignStatus.DRAFT).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(101))
                .andExpect(jsonPath("$.campaignCode").value("SUMMER27"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
        // VERIFY
        verify(service).createCampaign(any(CreateCampaignRequest.class));
    }

    @Test
    void createCampaignRejectsInvalidRequestBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - required fields and positive identifiers
        // ARRANGE
        String invalidJson = """
                {"campaignCode":"","campaignName":"","promoCode":"","offerId":0,"offerVersionNumber":0}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns")
                .contentType(MediaType.APPLICATION_JSON).content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void getAllCampaignsReturnsPagedResultsAndForwardsFiltersAndPageable() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - filtered pagination endpoint
        // ARRANGE
        CampaignResponse item = CampaignResponse.builder().id(1L)
                .campaignCode("C1").status(CampaignStatus.DRAFT).build();
        when(service.getAllCampaigns(any(CampaignFilterRequest.class), any()))
                .thenReturn(new PageImpl<>(List.of(item), PageRequest.of(0, 20), 1));

        // ACT
        var result = mvc.perform(get("/api/v1/admin/campaigns")
                .param("page", "0").param("size", "20")
                .param("status", "DRAFT").param("campaignName", "summer"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].campaignCode").value("C1"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(20));
        // VERIFY
        verify(service).getAllCampaigns(any(CampaignFilterRequest.class), any());
    }

    @Test
    void getCampaignByCodeReturns200AndDelegatesCode() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - retrieve by business code
        // ARRANGE
        when(service.getCampaignByCode("C1"))
                .thenReturn(CampaignResponse.builder().campaignCode("C1").build());

        // ACT
        var result = mvc.perform(get("/api/v1/admin/campaigns/C1"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.campaignCode").value("C1"));
        // VERIFY
        verify(service).getCampaignByCode("C1");
    }

    @Test
    void updateCampaignReturns200AndDelegatesCampaignCodeAndRequest() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - update campaign
        // ARRANGE
        UpdateCampaignRequest request = new UpdateCampaignRequest();
        request.setVersion(0L);
        request.setCampaignName("Updated");
        request.setPromoCode("NEW20");
        request.setStartAt(LocalDateTime.parse("2027-01-01T00:00:00"));
        request.setEndAt(LocalDateTime.parse("2027-01-31T23:59:59"));
        request.setOfferId(1L);
        request.setOfferVersionNumber(1L);
        when(service.updateCampaign(eq("C1"), any(UpdateCampaignRequest.class)))
                .thenReturn(CampaignResponse.builder().campaignCode("C1")
                        .campaignName("Updated").build());

        // ACT
        var result = mvc.perform(put("/api/v1/admin/campaigns/C1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.campaignCode").value("C1"))
                .andExpect(jsonPath("$.campaignName").value("Updated"));
        // VERIFY
        verify(service).updateCampaign(eq("C1"), any(UpdateCampaignRequest.class));
    }

    @Test
    void updateCampaignRejectsMissingVersionBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - optimistic-lock version is required
        // ARRANGE
        String invalidJson = """
                {"campaignName":"Updated","promoCode":"NEW20",
                 "startAt":"2027-01-01T00:00:00","endAt":"2027-01-31T23:59:59",
                 "offerId":1,"offerVersionNumber":1}
                """;

        // ACT
        var result = mvc.perform(put("/api/v1/admin/campaigns/C1")
                .contentType(MediaType.APPLICATION_JSON).content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void activateCampaignReturns200AndActiveStatus() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - activation endpoint
        // ARRANGE
        when(service.activateCampaign("C1"))
                .thenReturn(CampaignResponse.builder().campaignCode("C1")
                        .status(CampaignStatus.ACTIVE).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/C1/activate"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
        // VERIFY
        verify(service).activateCampaign("C1");
    }

    @Test
    void deactivateCampaignReturns200AndInactiveStatus() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - deactivation endpoint
        // ARRANGE
        when(service.deactivateCampaign("C1"))
                .thenReturn(CampaignResponse.builder().campaignCode("C1")
                        .status(CampaignStatus.INACTIVE).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/C1/deactivate"));

        // ASSERT
        result.andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE"));
        // VERIFY
        verify(service).deactivateCampaign("C1");
    }

    @Test
    void cloneCampaignReturns201AndClonedCampaign() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - clone campaign
        // ARRANGE
        CloneCampaignRequest request = new CloneCampaignRequest();
        request.setCampaignCode("C2");
        request.setCampaignName("Clone");
        request.setPromoCode("CLONE20");
        request.setStartAt(LocalDateTime.parse("2028-01-01T00:00:00"));
        request.setEndAt(LocalDateTime.parse("2028-01-31T23:59:59"));
        when(service.cloneCampaign(eq("C1"), any(CloneCampaignRequest.class)))
                .thenReturn(CampaignResponse.builder().id(2L).campaignCode("C2").build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/C1/clone")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.campaignCode").value("C2"));
        // VERIFY
        verify(service).cloneCampaign(eq("C1"), any(CloneCampaignRequest.class));
    }

    @Test
    void cloneCampaignRejectsMissingRequiredFieldsBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - clone request validation
        // ARRANGE
        String invalidJson = """
                {"campaignCode":"","campaignName":"","promoCode":""}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/C1/clone")
                .contentType(MediaType.APPLICATION_JSON).content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }
}