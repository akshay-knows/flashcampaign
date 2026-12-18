package com.flashcampaign.redemption.usage.repository;

import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@ActiveProfiles("test")
class CustomerCampaignUsageRepositoryTest {

    @Autowired
    private CustomerCampaignUsageRepository repository;

    @Test
    void findByCampaignCodeAndCustomerIdReturnsMatchingUsageRow() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        CustomerCampaignUsage saved = repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-USAGE-1")
                .customerId("CUST-101")
                .reservedCount(2)
                .confirmedCount(3)
                .build());

        // ACT
        var result = repository.findByCampaignCodeAndCustomerId("CMP-USAGE-1", "CUST-101");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getReservedCount()).isEqualTo(2);
        assertThat(result.get().getConfirmedCount()).isEqualTo(3);
        // VERIFY
        // The composite business key resolves the matching customer usage row.
    }

    @Test
    void findByCampaignCodeAndCustomerIdReturnsEmptyForUnknownCompositeKey() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST
        // ARRANGE
        String campaignCode = "CMP-UNKNOWN";
        String customerId = "CUST-UNKNOWN";

        // ACT
        var result = repository.findByCampaignCodeAndCustomerId(campaignCode, customerId);

        // ASSERT
        assertThat(result).isEmpty();
        // VERIFY
        // Both campaign and customer values are required to identify a usage row.
    }

    @Test
    void findByCampaignCodeAndCustomerIdForUpdateReturnsMatchingLockedUsageRow() {
        // TEST TYPE: REPOSITORY LOCK-QUERY TEST
        // ARRANGE
        CustomerCampaignUsage saved = repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-USAGE-LOCK")
                .customerId("CUST-LOCK")
                .reservedCount(1)
                .confirmedCount(4)
                .build());

        // ACT
        var result = repository.findByCampaignCodeAndCustomerIdForUpdate("CMP-USAGE-LOCK", "CUST-LOCK");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        // VERIFY
        // The pessimistic-lock query resolves the expected row inside the active JPA transaction.
    }

    @Test
    void findMaximumUsageByCampaignCodeReturnsLargestReservedPlusConfirmedCount() {
        // TEST TYPE: AGGREGATE REPOSITORY QUERY TEST
        // ARRANGE
        repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-MAX-USAGE").customerId("CUST-1")
                .reservedCount(1).confirmedCount(2).build());
        repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-MAX-USAGE").customerId("CUST-2")
                .reservedCount(2).confirmedCount(4).build());
        repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-MAX-USAGE").customerId("CUST-3")
                .reservedCount(3).confirmedCount(1).build());
        repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-OTHER").customerId("CUST-4")
                .reservedCount(50).confirmedCount(50).build());

        // ACT
        Integer maximum = repository.findMaximumUsageByCampaignCode("CMP-MAX-USAGE");

        // ASSERT
        assertThat(maximum).isEqualTo(6);
        // VERIFY
        // The aggregate uses max(reserved + confirmed) and ignores other campaigns.
    }

    @Test
    void findMaximumUsageByCampaignCodeReturnsZeroWhenCampaignHasNoUsageRows() {
        // TEST TYPE: EDGE-CASE REPOSITORY TEST - COALESCE on empty aggregate
        // ARRANGE
        String campaignCode = "CMP-NO-USAGE";

        // ACT
        Integer maximum = repository.findMaximumUsageByCampaignCode(campaignCode);

        // ASSERT
        assertThat(maximum).isZero();
        // VERIFY
        // COALESCE converts the empty aggregate result to zero for policy update validation.
    }

    @Test
    void compositeCampaignAndCustomerUniqueConstraintRejectsDuplicateUsageRows() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST - unique composite key
        // ARRANGE
        repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-UNIQUE-USAGE")
                .customerId("CUST-1")
                .reservedCount(0)
                .confirmedCount(0)
                .build());

        // ACT
        // ASSERT
        assertThatThrownBy(() -> repository.saveAndFlush(CustomerCampaignUsage.builder()
                .campaignCode("CMP-UNIQUE-USAGE")
                .customerId("CUST-1")
                .reservedCount(1)
                .confirmedCount(0)
                .build())).isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
        // VERIFY
        // The composite unique key allows one usage counter row per campaign and customer.
    }
}