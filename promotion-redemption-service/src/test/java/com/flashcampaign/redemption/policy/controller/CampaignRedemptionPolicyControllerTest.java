package com.flashcampaign.redemption.policy.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.redemption.policy.dto.request.CreateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdatePolicyStatusRequest;
import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.service.CampaignRedemptionPolicyService;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = CampaignRedemptionPolicyController.class, properties = "services.catalog.base-url=http://localhost:8081")
class CampaignRedemptionPolicyControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private CampaignRedemptionPolicyService service;

    @Test
    void createPolicyReturns201AndPassesRequestToService() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - create policy
        // ARRANGE
        CreateCampaignRedemptionPolicyRequest request = new CreateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(1000);
        request.setMaxPerCustomer(2);
        when(service.createPolicy(eq("CMP-1"), any(CreateCampaignRedemptionPolicyRequest.class)))
                .thenReturn(CampaignRedemptionPolicyResponse.builder().id(1L)
                        .campaignCode("CMP-1").maxRedemptions(1000).maxPerCustomer(2)
                        .status(PolicyStatus.ACTIVE).build());

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/CMP-1/redemption-policy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.maxRedemptions").value(1000))
                .andExpect(jsonPath("$.maxPerCustomer").value(2));
        // VERIFY
        verify(service).createPolicy(eq("CMP-1"), any(CreateCampaignRedemptionPolicyRequest.class));
    }

    @Test
    void createPolicyRejectsNonPositiveLimitsBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - request DTO validation
        // ARRANGE
        String invalidJson = """
                {"maxRedemptions":0,"maxPerCustomer":-1}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/CMP-1/redemption-policy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void createPolicyRejectsMissingLimitFieldsBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - mandatory fields absent
        // ARRANGE
        String invalidJson = """
                {"maxPerCustomer":2}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/admin/campaigns/CMP-1/redemption-policy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void getPolicyReturns200AndDelegatesCampaignCode() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - retrieve policy
        // ARRANGE
        when(service.getPolicy("CMP-1"))
                .thenReturn(CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").maxRedemptions(100).build());

        // ACT
        var result = mvc.perform(get("/api/v1/admin/campaigns/CMP-1/redemption-policy"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.campaignCode").value("CMP-1"))
                .andExpect(jsonPath("$.maxRedemptions").value(100));
        // VERIFY
        verify(service).getPolicy("CMP-1");
    }

    @Test
    void updatePolicyReturns200AndPassesNewLimits() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - update policy limits
        // ARRANGE
        UpdateCampaignRedemptionPolicyRequest request = new UpdateCampaignRedemptionPolicyRequest();
        request.setMaxRedemptions(2000);
        request.setMaxPerCustomer(3);
        when(service.updatePolicy(eq("CMP-1"), any(UpdateCampaignRedemptionPolicyRequest.class)))
                .thenReturn(CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").maxRedemptions(2000).maxPerCustomer(3).build());

        // ACT
        var result = mvc.perform(patch("/api/v1/admin/campaigns/CMP-1/redemption-policy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.maxRedemptions").value(2000))
                .andExpect(jsonPath("$.maxPerCustomer").value(3));
        // VERIFY
        verify(service).updatePolicy(eq("CMP-1"), any(UpdateCampaignRedemptionPolicyRequest.class));
    }

    @Test
    void updatePolicyRejectsNonPositiveLimitBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - request DTO validation
        // ARRANGE
        String invalidJson = """
                {"maxRedemptions":100,"maxPerCustomer":0}
                """;

        // ACT
        var result = mvc.perform(patch("/api/v1/admin/campaigns/CMP-1/redemption-policy")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void updatePolicyStatusReturns200AndDelegatesRequestedStatus() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - policy status transition
        // ARRANGE
        UpdatePolicyStatusRequest request = new UpdatePolicyStatusRequest();
        request.setStatus(PolicyStatus.INACTIVE);
        when(service.updatePolicyStatus("CMP-1", PolicyStatus.INACTIVE))
                .thenReturn(CampaignRedemptionPolicyResponse.builder()
                        .campaignCode("CMP-1").status(PolicyStatus.INACTIVE).build());

        // ACT
        var result = mvc.perform(patch("/api/v1/admin/campaigns/CMP-1/redemption-policy/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("INACTIVE"));
        // VERIFY
        verify(service).updatePolicyStatus("CMP-1", PolicyStatus.INACTIVE);
    }

    @Test
    void updatePolicyStatusRejectsMissingStatusBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - status is required
        // ARRANGE
        String invalidJson = """
                {}
                """;

        // ACT
        var result = mvc.perform(patch("/api/v1/admin/campaigns/CMP-1/redemption-policy/status")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }
}