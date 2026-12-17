package com.flashcampaign.catalog.campaign.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.catalog.campaign.dto.request.*;
import com.flashcampaign.catalog.campaign.dto.response.CampaignResponse;
import com.flashcampaign.catalog.campaign.enums.CampaignStatus;
import com.flashcampaign.catalog.campaign.service.CampaignService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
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
 @Autowired MockMvc mvc;
 @Autowired ObjectMapper mapper;
 @MockitoBean CampaignService service;

 @Test void createCampaignReturns201AndResponse() throws Exception {
  CreateCampaignRequest req=new CreateCampaignRequest(); req.setCampaignCode("SUMMER27"); req.setCampaignName("Summer Sale"); req.setPromoCode("SUMMER20"); req.setStartAt(LocalDateTime.parse("2027-01-01T00:00:00")); req.setEndAt(LocalDateTime.parse("2027-01-31T23:59:59")); req.setOfferId(1L); req.setOfferVersionNumber(1L);
  CampaignResponse response=CampaignResponse.builder().id(101L).campaignCode("SUMMER27").campaignName("Summer Sale").promoCode("SUMMER20").status(CampaignStatus.DRAFT).build();
  when(service.createCampaign(any())).thenReturn(response);
  mvc.perform(post("/api/v1/admin/campaigns").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req)))
   .andExpect(status().isCreated()).andExpect(jsonPath("$.id").value(101)).andExpect(jsonPath("$.campaignCode").value("SUMMER27"));
  verify(service).createCampaign(any(CreateCampaignRequest.class));
 }
 @Test void createCampaignRejectsInvalidBodyBeforeService() throws Exception {
  mvc.perform(post("/api/v1/admin/campaigns").contentType(MediaType.APPLICATION_JSON).content("{\"campaignCode\":\"\",\"campaignName\":\"\",\"promoCode\":\"\",\"offerId\":0,\"offerVersionNumber\":0}"))
   .andExpect(status().isBadRequest());
  verifyNoInteractions(service);
 }
 @Test void getAllCampaignsReturnsPage() throws Exception {
  CampaignResponse item=CampaignResponse.builder().id(1L).campaignCode("C1").status(CampaignStatus.DRAFT).build();
  when(service.getAllCampaigns(any(),any())).thenReturn(new PageImpl<>(List.of(item),PageRequest.of(0,20),1));
  mvc.perform(get("/api/v1/admin/campaigns").param("page","0").param("size","20"))
   .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].campaignCode").value("C1")).andExpect(jsonPath("$.totalElements").value(1));
  verify(service).getAllCampaigns(any(CampaignFilterRequest.class),any());
 }
 @Test void getCampaignByCodeReturns200() throws Exception {
  when(service.getCampaignByCode("C1")).thenReturn(CampaignResponse.builder().campaignCode("C1").build());
  mvc.perform(get("/api/v1/admin/campaigns/C1")).andExpect(status().isOk()).andExpect(jsonPath("$.campaignCode").value("C1"));
  verify(service).getCampaignByCode("C1");
 }
 @Test void updateCampaignReturns200() throws Exception {
  UpdateCampaignRequest req=new UpdateCampaignRequest(); req.setVersion(0L); req.setCampaignName("Updated"); req.setPromoCode("NEW20"); req.setStartAt(LocalDateTime.parse("2027-01-01T00:00:00")); req.setEndAt(LocalDateTime.parse("2027-01-31T23:59:59")); req.setOfferId(1L); req.setOfferVersionNumber(1L);
  when(service.updateCampaign(eq("C1"),any())).thenReturn(CampaignResponse.builder().campaignCode("C1").campaignName("Updated").build());
  mvc.perform(put("/api/v1/admin/campaigns/C1").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isOk()).andExpect(jsonPath("$.campaignName").value("Updated"));
  verify(service).updateCampaign(eq("C1"),any(UpdateCampaignRequest.class));
 }
 @Test void activateCampaignReturns200() throws Exception {
  when(service.activateCampaign("C1")).thenReturn(CampaignResponse.builder().campaignCode("C1").status(CampaignStatus.ACTIVE).build());
  mvc.perform(post("/api/v1/admin/campaigns/C1/activate")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("ACTIVE"));
  verify(service).activateCampaign("C1");
 }
 @Test void deactivateCampaignReturns200() throws Exception {
  when(service.deactivateCampaign("C1")).thenReturn(CampaignResponse.builder().campaignCode("C1").status(CampaignStatus.INACTIVE).build());
  mvc.perform(post("/api/v1/admin/campaigns/C1/deactivate")).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE"));
  verify(service).deactivateCampaign("C1");
 }
 @Test void cloneCampaignReturns201() throws Exception {
  CloneCampaignRequest req=new CloneCampaignRequest(); req.setCampaignCode("C2"); req.setCampaignName("Clone"); req.setPromoCode("CLONE20"); req.setStartAt(LocalDateTime.parse("2028-01-01T00:00:00")); req.setEndAt(LocalDateTime.parse("2028-01-31T23:59:59"));
  when(service.cloneCampaign(eq("C1"),any())).thenReturn(CampaignResponse.builder().id(2L).campaignCode("C2").build());
  mvc.perform(post("/api/v1/admin/campaigns/C1/clone").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isCreated()).andExpect(jsonPath("$.campaignCode").value("C2"));
  verify(service).cloneCampaign(eq("C1"),any(CloneCampaignRequest.class));
 }
}