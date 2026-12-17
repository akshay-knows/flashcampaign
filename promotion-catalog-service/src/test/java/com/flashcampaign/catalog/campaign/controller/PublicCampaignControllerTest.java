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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(PublicCampaignController.class)
class PublicCampaignControllerTest {
 @Autowired MockMvc mvc; @MockitoBean CampaignService service;
 @Test void getActiveCampaignsReturnsPage() throws Exception {
  when(service.getActiveCampaigns(any())).thenReturn(new PageImpl<>(List.of(CampaignResponse.builder().campaignCode("C1").status(CampaignStatus.ACTIVE).build()),PageRequest.of(0,20),1));
  mvc.perform(get("/api/v1/campaigns/active")).andExpect(status().isOk()).andExpect(jsonPath("$.content[0].campaignCode").value("C1"));
  verify(service).getActiveCampaigns(any());
 }
 @Test void getPublicCampaignReturnsCampaign() throws Exception {
  when(service.getPublicCampaign("C1")).thenReturn(CampaignResponse.builder().campaignCode("C1").status(CampaignStatus.ACTIVE).build());
  mvc.perform(get("/api/v1/campaigns/C1")).andExpect(status().isOk()).andExpect(jsonPath("$.campaignCode").value("C1"));
  verify(service).getPublicCampaign("C1");
 }
}