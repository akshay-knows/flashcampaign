package com.flashcampaign.redemption.policy.mapper;

import com.flashcampaign.redemption.policy.dto.response.CampaignRedemptionPolicyResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class CampaignRedemptionPolicyMapperTest {

    private final CampaignRedemptionPolicyMapper mapper = new CampaignRedemptionPolicyMapper();

    @Test
    void toResponseMapsPolicyAndCalculatesRemainingCapacity() {
        // TEST TYPE: PRIMARY MAPPER TEST
        // ARRANGE
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").maxRedemptions(100).maxPerCustomer(3)
                .reservedCount(12).confirmedCount(18).status(PolicyStatus.ACTIVE).build();
        ReflectionTestUtils.setField(policy, "id", 11L);

        // ACT
        CampaignRedemptionPolicyResponse response = mapper.toResponse(policy);

        // ASSERT
        assertAll(
                () -> assertEquals(11L, response.getId()),
                () -> assertEquals("CMP-1", response.getCampaignCode()),
                () -> assertEquals(100, response.getMaxRedemptions()),
                () -> assertEquals(3, response.getMaxPerCustomer()),
                () -> assertEquals(12, response.getReservedCount()),
                () -> assertEquals(18, response.getConfirmedCount()),
                () -> assertEquals(70, response.getAvailableRedemptions()),
                () -> assertEquals(PolicyStatus.ACTIVE, response.getStatus())
        );
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }

    @Test
    void toResponseCalculatesZeroRemainingCapacityWhenAllSlotsAreAllocated() {
        // TEST TYPE: EDGE-CASE MAPPER TEST
        // ARRANGE
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").maxRedemptions(20).maxPerCustomer(2)
                .reservedCount(8).confirmedCount(12).status(PolicyStatus.INACTIVE).build();

        // ACT
        CampaignRedemptionPolicyResponse response = mapper.toResponse(policy);

        // ASSERT
        assertEquals(0, response.getAvailableRedemptions());
        assertEquals(PolicyStatus.INACTIVE, response.getStatus());
        // VERIFY
        // This mapper is a pure transformation and has no collaborators to verify.
    }
}