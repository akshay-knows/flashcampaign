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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
@WebMvcTest(InternalPromotionController.class)
class InternalPromotionControllerTest {
 @Autowired MockMvc mvc; @MockitoBean CampaignService service;
 @Test void getPromotionDetailsDelegatesAndReturns200() throws Exception {
  when(service.getPromotionDetailsByPromoCode("SUMMER20")).thenReturn(CampaignPromotionDetailsResponse.builder().build());
  mvc.perform(get("/api/v1/internal/promotions/SUMMER20")).andExpect(status().isOk());
  verify(service).getPromotionDetailsByPromoCode("SUMMER20");
 }
}