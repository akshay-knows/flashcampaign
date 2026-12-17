package com.flashcampaign.redemption.policy.mapper;

import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CampaignRedemptionPolicyMapperTest {

    private final CampaignRedemptionPolicyMapper mapper = new CampaignRedemptionPolicyMapper();

    @Test
    void toResponseMapsPolicyAndCalculatesRemainingCapacity() {
        // Arrange
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .id(11L).campaignCode("CMP-1").maxRedemptions(100).maxPerCustomer(3)
                .reservedCount(12).confirmedCount(18).status(PolicyStatus.ACTIVE).build();

        // Act
        CampaignRedemptionPolicyResponse response = mapper.toResponse(policy);

        // Assert
        assertEquals(11L, response.getId());
        assertEquals("CMP-1", response.getCampaignCode());
        assertEquals(100, response.getMaxRedemptions());
        assertEquals(3, response.getMaxPerCustomer());
        assertEquals(12, response.getReservedCount());
        assertEquals(18, response.getConfirmedCount());
        assertEquals(70, response.getAvailableRedemptions());
        assertEquals(PolicyStatus.ACTIVE, response.getStatus());
    }

    @Test
    void toResponseReturnsZeroWhenAllCapacityIsAllocated() {
        // Arrange
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").maxRedemptions(20).maxPerCustomer(2)
                .reservedCount(8).confirmedCount(12).status(PolicyStatus.INACTIVE).build();

        // Act
        CampaignRedemptionPolicyResponse response = mapper.toResponse(policy);

        // Assert
        assertEquals(0, response.getAvailableRedemptions());
        assertEquals(PolicyStatus.INACTIVE, response.getStatus());
    }
}