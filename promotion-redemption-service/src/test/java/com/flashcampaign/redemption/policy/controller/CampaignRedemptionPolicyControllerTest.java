package com.flashcampaign.redemption.policy.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.redemption.policy.dto.request.*;
import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.service.CampaignRedemptionPolicyService;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(CampaignRedemptionPolicyController.class)
class CampaignRedemptionPolicyControllerTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @MockitoBean CampaignRedemptionPolicyService service;
 @Test void createPolicyReturns201() throws Exception {
  CreateCampaignRedemptionPolicyRequest req=new CreateCampaignRedemptionPolicyRequest(); req.setMaxRedemptions(1000); req.setMaxPerCustomer(2);
  when(service.createPolicy(eq("CMP1"),any())).thenReturn(CampaignRedemptionPolicyResponse.builder().id(1L).campaignCode("CMP1").maxRedemptions(1000).maxPerCustomer(2).status(PolicyStatus.ACTIVE).build());
  mvc.perform(post("/api/v1/admin/campaigns/CMP1/redemption-policy").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isCreated()).andExpect(jsonPath("$.maxRedemptions").value(1000));
  verify(service).createPolicy(eq("CMP1"),any(CreateCampaignRedemptionPolicyRequest.class));
 }
 @Test void createPolicyRejectsInvalidBody() throws Exception {
  mvc.perform(post("/api/v1/admin/campaigns/CMP1/redemption-policy").contentType(MediaType.APPLICATION_JSON).content("{\"maxRedemptions\":0,\"maxPerCustomer\":-1}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
 @Test void getPolicyReturns200() throws Exception {
  when(service.getPolicy("CMP1")).thenReturn(CampaignRedemptionPolicyResponse.builder().campaignCode("CMP1").maxRedemptions(100).build());
  mvc.perform(get("/api/v1/admin/campaigns/CMP1/redemption-policy")).andExpect(status().isOk()).andExpect(jsonPath("$.campaignCode").value("CMP1")); verify(service).getPolicy("CMP1");
 }
 @Test void updatePolicyReturns200() throws Exception {
  UpdateCampaignRedemptionPolicyRequest req=new UpdateCampaignRedemptionPolicyRequest(); req.setMaxRedemptions(2000); req.setMaxPerCustomer(3);
  when(service.updatePolicy(eq("CMP1"),any())).thenReturn(CampaignRedemptionPolicyResponse.builder().campaignCode("CMP1").maxRedemptions(2000).maxPerCustomer(3).build());
  mvc.perform(patch("/api/v1/admin/campaigns/CMP1/redemption-policy").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isOk()).andExpect(jsonPath("$.maxRedemptions").value(2000)); verify(service).updatePolicy(eq("CMP1"),any(UpdateCampaignRedemptionPolicyRequest.class));
 }
 @Test void updatePolicyStatusReturns200() throws Exception {
  UpdatePolicyStatusRequest req=new UpdatePolicyStatusRequest(); req.setStatus(PolicyStatus.INACTIVE);
  when(service.updatePolicyStatus("CMP1",PolicyStatus.INACTIVE)).thenReturn(CampaignRedemptionPolicyResponse.builder().campaignCode("CMP1").status(PolicyStatus.INACTIVE).build());
  mvc.perform(patch("/api/v1/admin/campaigns/CMP1/redemption-policy/status").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isOk()).andExpect(jsonPath("$.status").value("INACTIVE")); verify(service).updatePolicyStatus("CMP1",PolicyStatus.INACTIVE);
 }
}