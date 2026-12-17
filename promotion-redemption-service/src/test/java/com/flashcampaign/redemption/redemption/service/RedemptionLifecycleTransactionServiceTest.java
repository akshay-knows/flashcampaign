package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.RedemptionConflictException;
import com.flashcampaign.redemption.common.exception.ReservationExpiredException;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionLifecycleTransactionServiceTest {

    @Mock
    private RedemptionRepository redemptionRepository;

    @Mock
    private CampaignRedemptionPolicyRepository policyRepository;

    @Mock
    private CustomerCampaignUsageRepository usageRepository;

    @Mock
    private RedemptionMapper mapper;

    private final Clock clock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void confirmMovesReservedCountsToConfirmedAndStoresOrderReference() {
        // Arrange
        RedemptionLifecycleTransactionService service = new RedemptionLifecycleTransactionService(
                redemptionRepository, policyRepository, usageRepository, mapper, clock);
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .reservedCount(2).confirmedCount(3).maxRedemptions(10).maxPerCustomer(2)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(1).build();
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference(" ORDER-9 ");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1")).thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);
        RedemptionResponse response = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(mapper.toResponse(redemption)).thenReturn(response);

        // Act
        RedemptionResponse actual = service.confirm("RSV-1", request);

        // Assert
        assertSame(response, actual);
        assertEquals(RedemptionStatus.CONFIRMED, redemption.getStatus());
        assertEquals("ORDER-9", redemption.getOrderReference());
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), redemption.getConfirmedAt());
        assertEquals(1, policy.getReservedCount());
        assertEquals(4, policy.getConfirmedCount());
        assertEquals(0, usage.getReservedCount());
        assertEquals(2, usage.getConfirmedCount());
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
    }

    @Test
    void confirmSameOrderAgainIsIdempotentAndDoesNotChangeCounters() {
        // Arrange
        RedemptionLifecycleTransactionService service = new RedemptionLifecycleTransactionService(
                redemptionRepository, policyRepository, usageRepository, mapper, clock);
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .orderReference("ORDER-9").build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1").customerId("CUST-1").build();
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-9");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1")).thenReturn(Optional.of(redemption));
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().reservationCode("RSV-1").build());

        // Act
        service.confirm("RSV-1", request);

        // Assert / Verify
        verifyNoInteractionsAfterMapping();
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void confirmRejectsAlreadyConfirmedReservationForDifferentOrder() {
        // Arrange
        RedemptionLifecycleTransactionService service = new RedemptionLifecycleTransactionService(
                redemptionRepository, policyRepository, usageRepository, mapper, clock);
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .orderReference("ORDER-9").build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1").customerId("CUST-1").build();
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-10");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1")).thenReturn(Optional.of(redemption));

        // Act / Assert
        assertThrows(RedemptionConflictException.class, () -> service.confirm("RSV-1", request));
    }

    @Test
    void expireIfDueReturnsFalseForNonReservedOrNotYetExpiredReservation() {
        // Arrange
        RedemptionLifecycleTransactionService service = new RedemptionLifecycleTransactionService(
                redemptionRepository, policyRepository, usageRepository, mapper, clock);
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1").campaignCode("CMP-1")
                .customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 1)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1").customerId("CUST-1").build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1")).thenReturn(Optional.of(redemption));

        // Act
        boolean expired = service.expireIfDue("RSV-1");

        // Assert / Verify
        assertFalse(expired);
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    private void verifyNoInteractionsAfterMapping() {
        verify(mapper).toResponse(any(Redemption.class));
    }
}