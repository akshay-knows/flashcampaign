package com.flashcampaign.redemption.policy.mapper;

import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CampaignRedemptionPolicyMapper {

    public CampaignRedemptionPolicyResponse toResponse(
            CampaignRedemptionPolicy policy) {

        log.debug(
                "Mapping CampaignRedemptionPolicy to response. campaignCode={}",
                policy.getCampaignCode()
        );

        // Calculate remaining campaign redemption capacity.
        int availableRedemptions =
                policy.getMaxRedemptions()
                        - policy.getReservedCount()
                        - policy.getConfirmedCount();

        return CampaignRedemptionPolicyResponse.builder()
                .id(policy.getId())
                .campaignCode(policy.getCampaignCode())
                .maxRedemptions(policy.getMaxRedemptions())
                .maxPerCustomer(policy.getMaxPerCustomer())
                .reservedCount(policy.getReservedCount())
                .confirmedCount(policy.getConfirmedCount())
                .availableRedemptions(availableRedemptions)
                .status(policy.getStatus())
                .createdAt(policy.getCreatedAt())
                .updatedAt(policy.getUpdatedAt())
                .build();
    }
}