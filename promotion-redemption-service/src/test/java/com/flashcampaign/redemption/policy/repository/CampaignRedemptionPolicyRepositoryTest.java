package com.flashcampaign.redemption.policy.repository;

import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles("test")
class CampaignRedemptionPolicyRepositoryTest {

    @Autowired
    private CampaignRedemptionPolicyRepository repository;

    @Test
    void findByCampaignCodeReturnsPersistedPolicy() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        CampaignRedemptionPolicy saved = repository.saveAndFlush(CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-POLICY-1")
                .maxRedemptions(100)
                .maxPerCustomer(3)
                .reservedCount(4)
                .confirmedCount(8)
                .status(PolicyStatus.ACTIVE)
                .build());

        // ACT
        var result = repository.findByCampaignCode("CMP-POLICY-1");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getReservedCount()).isEqualTo(4);
        assertThat(result.get().getConfirmedCount()).isEqualTo(8);
        assertThat(result.get().getStatus()).isEqualTo(PolicyStatus.ACTIVE);
        // VERIFY
        // The saved row and returned field values verify the derived query.
    }

    @Test
    void findByCampaignCodeReturnsEmptyWhenPolicyDoesNotExist() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        String unknownCampaignCode = "CMP-DOES-NOT-EXIST";

        // ACT
        var result = repository.findByCampaignCode(unknownCampaignCode);

        // ASSERT
        assertThat(result).isEmpty();
        // VERIFY
        // An unknown business key produces an empty Optional rather than an exception.
    }

    @Test
    void existsByCampaignCodeDistinguishesExistingAndUnknownCampaigns() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        repository.saveAndFlush(CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-EXISTS")
                .maxRedemptions(20)
                .maxPerCustomer(2)
                .reservedCount(0)
                .confirmedCount(0)
                .status(PolicyStatus.ACTIVE)
                .build());

        // ACT
        boolean existing = repository.existsByCampaignCode("CMP-EXISTS");
        boolean missing = repository.existsByCampaignCode("CMP-MISSING");

        // ASSERT
        assertThat(existing).isTrue();
        assertThat(missing).isFalse();
        // VERIFY
        // The existence query returns true only for a persisted matching business key.
    }

    @Test
    void findByCampaignCodeForUpdateReturnsMatchingPolicyInsideRepositoryTransaction() {
        // TEST TYPE: REPOSITORY LOCK-QUERY TEST
        // ARRANGE
        CampaignRedemptionPolicy saved = repository.saveAndFlush(CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-LOCK")
                .maxRedemptions(50)
                .maxPerCustomer(2)
                .reservedCount(1)
                .confirmedCount(1)
                .status(PolicyStatus.ACTIVE)
                .build());

        // ACT
        var result = repository.findByCampaignCodeForUpdate("CMP-LOCK");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getCampaignCode()).isEqualTo("CMP-LOCK");
        // VERIFY
        // The lock query resolves the expected policy row within the @DataJpaTest transaction.
    }

    @Test
    void campaignCodeUniqueConstraintRejectsDuplicatePolicyRows() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST - database uniqueness constraint
        // ARRANGE
        repository.saveAndFlush(CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-UNIQUE")
                .maxRedemptions(10)
                .maxPerCustomer(1)
                .reservedCount(0)
                .confirmedCount(0)
                .status(PolicyStatus.ACTIVE)
                .build());

        // ACT
        // ASSERT
        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(CampaignRedemptionPolicy.builder()
                        .campaignCode("CMP-UNIQUE")
                        .maxRedemptions(20)
                        .maxPerCustomer(2)
                        .reservedCount(0)
                        .confirmedCount(0)
                        .status(PolicyStatus.ACTIVE)
                        .build()));
        // VERIFY
        // The database unique constraint prevents duplicate campaign policies.
    }
}