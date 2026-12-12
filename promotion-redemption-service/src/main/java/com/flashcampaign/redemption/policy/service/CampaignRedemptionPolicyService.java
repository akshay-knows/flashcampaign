package com.flashcampaign.redemption.policy.service;

import com.flashcampaign.redemption.policy.dto.request.CreateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.request.UpdateCampaignRedemptionPolicyRequest;
import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;


public interface CampaignRedemptionPolicyService {

    CampaignRedemptionPolicyResponse createPolicy(
            String campaignCode,
            CreateCampaignRedemptionPolicyRequest request
    );

    CampaignRedemptionPolicyResponse getPolicy(String campaignCode);

    CampaignRedemptionPolicyResponse updatePolicy(
            String campaignCode,
            UpdateCampaignRedemptionPolicyRequest request
    );

    CampaignRedemptionPolicyResponse updatePolicyStatus(
            String campaignCode,
            PolicyStatus status
    );
}