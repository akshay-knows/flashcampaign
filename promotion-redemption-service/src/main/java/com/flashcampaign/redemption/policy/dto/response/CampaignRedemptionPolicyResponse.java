package com.flashcampaign.redemption.policy.dto.response;


import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CampaignRedemptionPolicyResponse {

    private Long id;

    private String campaignCode;

    private Integer maxRedemptions;

    private Integer maxPerCustomer;

    private Integer reservedCount;

    private Integer confirmedCount;

    private Integer availableRedemptions;

    private PolicyStatus status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}