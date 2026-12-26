package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.service.RedemptionAnalyticsOutboxWriter;
import com.flashcampaign.redemption.common.exception.RedemptionConflictException;
import com.flashcampaign.redemption.common.exception.ReservationExpiredException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionLifecycleTransactionServiceTest {

    @Mock private RedemptionRepository redemptionRepository;
    @Mock private CampaignRedemptionPolicyRepository policyRepository;
    @Mock private CustomerCampaignUsageRepository usageRepository;
    @Mock private RedemptionMapper mapper;
    @Mock private RedemptionAnalyticsOutboxWriter analyticsOutboxWriter;

    private final Clock clock = Clock.fixed(
            Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
    private RedemptionLifecycleTransactionService service;

    @BeforeEach
    void setUp() {
        // Arrange common unit dependencies. Each test creates its own business data inline.
        service = new RedemptionLifecycleTransactionService(
                redemptionRepository, policyRepository, usageRepository, mapper, analyticsOutboxWriter, clock);
    }

    @Test
    void confirmMovesReservationCountersToConfirmedAndStoresNormalizedOrderReference() {
        // TEST TYPE: PRIMARY METHOD TEST - successful confirmation
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .reservedCount(2).confirmedCount(3).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(1).build();
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference(" ORDER-9 ");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(mapper.toResponse(redemption)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.confirm("RSV-1", request);

        // ASSERT
        assertSame(expected, actual);
        assertAll(
                () -> assertEquals(RedemptionStatus.CONFIRMED, redemption.getStatus()),
                () -> assertEquals("ORDER-9", redemption.getOrderReference()),
                () -> assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), redemption.getConfirmedAt()),
                () -> assertEquals(1, policy.getReservedCount()),
                () -> assertEquals(4, policy.getConfirmedCount()),
                () -> assertEquals(0, usage.getReservedCount()),
                () -> assertEquals(2, usage.getConfirmedCount())
        );

        // VERIFY
        InOrder lockOrder = inOrder(redemptionRepository, policyRepository, usageRepository);
        lockOrder.verify(redemptionRepository).findByReservationCode("RSV-1");
        lockOrder.verify(policyRepository).findByCampaignCodeForUpdate("CMP-1");
        lockOrder.verify(usageRepository).findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1");
        lockOrder.verify(redemptionRepository).findByReservationCodeForUpdate("RSV-1");
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_CONFIRMED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.RESERVED);
        verify(mapper).toResponse(redemption);
    }

    @Test
    void confirmIsIdempotentWhenAlreadyConfirmedForSameOrder() {
        // TEST TYPE: EDGE-CASE TEST - idempotent confirmation retry
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .orderReference("ORDER-9").build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").build();
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference(" ORDER-9 ");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().build());

        // ACT
        RedemptionResponse result = service.confirm("RSV-1", request);

        // ASSERT
        assertNotNull(result);
        // VERIFY
        verify(mapper).toResponse(redemption);
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void confirmRejectsAlreadyConfirmedReservationWhenOrderReferenceDiffers() {
        // TEST TYPE: NEGATIVE TEST - conflicting confirmation
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .orderReference("ORDER-9").build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-10");

        // ACT
        // ASSERT
        assertThrows(RedemptionConflictException.class, () -> service.confirm("RSV-1", request));
        // VERIFY
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @ParameterizedTest
    @EnumSource(value = RedemptionStatus.class, names = {"RELEASED", "EXPIRED"})
    void confirmRejectsReservationsThatAreNotInReservedState(RedemptionStatus currentStatus) {
        // TEST TYPE: NEGATIVE TEST - invalid lifecycle state
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(currentStatus).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-1");

        // ACT
        // ASSERT
        assertThrows(RedemptionConflictException.class, () -> service.confirm("RSV-1", request));
        // VERIFY
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void confirmMarksExpiredReservationAndFreesReservedCountersBeforeThrowing() {
        // TEST TYPE: EDGE-CASE TEST - confirmation exactly at expiry boundary
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 0)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(2).confirmedCount(4).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(2).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-1");

        // ACT
        // ASSERT
        assertThrows(ReservationExpiredException.class, () -> service.confirm("RSV-1", request));

        // VERIFY
        assertAll(
                () -> assertEquals(RedemptionStatus.EXPIRED, redemption.getStatus()),
                () -> assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), redemption.getExpiredAt()),
                () -> assertEquals("RESERVATION_TTL_EXPIRED", redemption.getReleaseReason()),
                () -> assertEquals(1, policy.getReservedCount()),
                () -> assertEquals(4, policy.getConfirmedCount()),
                () -> assertEquals(0, usage.getReservedCount()),
                () -> assertEquals(2, usage.getConfirmedCount())
        );
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_EXPIRED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.RESERVED);
        verifyNoInteractions(mapper);
    }

    @Test
    void confirmRejectsInconsistentReservedCountersWithoutSaving() {
        // TEST TYPE: NEGATIVE TEST - corrupted counter invariant
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(0).confirmedCount(0).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(0).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-1");

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.confirm("RSV-1", request));
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void releaseChangesReservedReservationToReleasedAndDecrementsReservedCounters() {
        // TEST TYPE: PRIMARY METHOD TEST - customer releases a live reservation
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(2).confirmedCount(1).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(1).build();
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason(" PAYMENT_FAILED ");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().build());

        // ACT
        service.release("RSV-1", request);

        // ASSERT
        assertAll(
                () -> assertEquals(RedemptionStatus.RELEASED, redemption.getStatus()),
                () -> assertEquals("PAYMENT_FAILED", redemption.getReleaseReason()),
                () -> assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), redemption.getReleasedAt()),
                () -> assertEquals(1, policy.getReservedCount()),
                () -> assertEquals(1, policy.getConfirmedCount()),
                () -> assertEquals(0, usage.getReservedCount()),
                () -> assertEquals(1, usage.getConfirmedCount())
        );
        // VERIFY
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_RELEASED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.RESERVED);
        verify(mapper).toResponse(redemption);
    }

    @Test
    void releaseMarksAlreadyExpiredReservedReservationAsExpired() {
        // TEST TYPE: EDGE-CASE TEST - release arrives at expiry boundary
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 0)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(1).confirmedCount(0).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(0).build();
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("CLIENT_CANCELLED");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().build());

        // ACT
        service.release("RSV-1", request);

        // ASSERT
        assertEquals(RedemptionStatus.EXPIRED, redemption.getStatus());
        assertEquals("RESERVATION_TTL_EXPIRED", redemption.getReleaseReason());
        assertNotNull(redemption.getExpiredAt());
        assertNull(redemption.getReleasedAt());
        assertEquals(0, policy.getReservedCount());
        assertEquals(0, usage.getReservedCount());
        // VERIFY
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_EXPIRED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.RESERVED);
        verify(mapper).toResponse(redemption);
    }

    @Test
    void releaseConfirmedRedemptionReversesConfirmedCampaignAndCustomerUsage() {
        // TEST TYPE: PRIMARY METHOD TEST - release after order cancellation
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(0).confirmedCount(2).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(0).confirmedCount(1).build();
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("ORDER_CANCELLED");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().build());

        // ACT
        service.release("RSV-1", request);

        // ASSERT
        assertEquals(RedemptionStatus.RELEASED, redemption.getStatus());
        assertEquals("ORDER_CANCELLED", redemption.getReleaseReason());
        assertEquals(1, policy.getConfirmedCount());
        assertEquals(0, usage.getConfirmedCount());
        assertEquals(0, policy.getReservedCount());
        assertEquals(0, usage.getReservedCount());
        // VERIFY
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_RELEASED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.CONFIRMED);
    }

    @ParameterizedTest
    @EnumSource(value = RedemptionStatus.class, names = {"RELEASED", "EXPIRED"})
    void releaseIsIdempotentForTerminalReservationStates(RedemptionStatus terminalStatus) {
        // TEST TYPE: EDGE-CASE TEST - repeated release on terminal status
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(terminalStatus).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(mapper.toResponse(redemption)).thenReturn(RedemptionResponse.builder().build());
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("RETRY");

        // ACT
        RedemptionResponse response = service.release("RSV-1", request);

        // ASSERT
        assertNotNull(response);
        assertEquals(terminalStatus, redemption.getStatus());
        // VERIFY
        verify(mapper).toResponse(redemption);
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void releaseRejectsInconsistentReservedCounters() {
        // TEST TYPE: NEGATIVE TEST - corrupted reserved counters
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(0).confirmedCount(0).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(0).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("CANCELLED");

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.release("RSV-1", request));
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }


    @Test
    void releaseRejectsInconsistentConfirmedCounters() {
        // TEST TYPE: NEGATIVE TEST - corrupted confirmed usage counters
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.CONFIRMED).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(0).confirmedCount(0).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(0).confirmedCount(1).build();
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("ORDER_CANCELLED");
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.release("RSV-1", request));
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void expireIfDueExpiresReservationAndFreesReservedCounters() {
        // TEST TYPE: PRIMARY METHOD TEST - scheduler expiration transition
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 9, 59)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(2).confirmedCount(3).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(2).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));
        when(redemptionRepository.saveAndFlush(redemption)).thenReturn(redemption);

        // ACT
        boolean expired = service.expireIfDue("RSV-1");

        // ASSERT
        assertTrue(expired);
        assertEquals(RedemptionStatus.EXPIRED, redemption.getStatus());
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 0), redemption.getExpiredAt());
        assertEquals("RESERVATION_TTL_EXPIRED", redemption.getReleaseReason());
        assertEquals(1, policy.getReservedCount());
        assertEquals(0, usage.getReservedCount());
        // VERIFY
        verify(policyRepository).save(policy);
        verify(usageRepository).save(usage);
        verify(redemptionRepository).saveAndFlush(redemption);
        verify(analyticsOutboxWriter).append(redemption,
                RedemptionAnalyticsEventType.REDEMPTION_EXPIRED,
                LocalDateTime.of(2027, 1, 1, 10, 0), RedemptionStatus.RESERVED);
        verifyNoInteractions(mapper);
    }

    @Test
    void expireIfDueReturnsFalseWhenReservationHasNotReachedExpiryTime() {
        // TEST TYPE: EDGE-CASE TEST - reservation expires in the future
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 1)).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));

        // ACT
        boolean expired = service.expireIfDue("RSV-1");

        // ASSERT
        assertFalse(expired);
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void expireIfDueReturnsFalseWhenRedemptionIsNotReserved() {
        // TEST TYPE: EDGE-CASE TEST - scheduler sees an already terminal reservation
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.CONFIRMED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 9, 0)).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));

        // ACT
        boolean expired = service.expireIfDue("RSV-1");

        // ASSERT
        assertFalse(expired);
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void expiryRejectsCorruptedReservedCountersWithoutSaving() {
        // TEST TYPE: NEGATIVE TEST - scheduler cannot safely decrement inconsistent counters
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        Redemption redemption = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 9, 0)).build();
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder()
                .campaignCode("CMP-1").reservedCount(0).confirmedCount(0).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-1").reservedCount(1).confirmedCount(0).build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1"))
                .thenReturn(Optional.of(redemption));

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.expireIfDue("RSV-1"));
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void lifecycleOperationsRejectWhenReservationDoesNotExistBeforeLockingAggregate() {
        // TEST TYPE: NEGATIVE TEST - missing reservation
        // ARRANGE
        when(redemptionRepository.findByReservationCode("RSV-MISSING")).thenReturn(Optional.empty());
        ConfirmRedemptionRequest confirmRequest = new ConfirmRedemptionRequest();
        confirmRequest.setOrderReference("ORDER-1");
        ReleaseRedemptionRequest releaseRequest = new ReleaseRedemptionRequest();
        releaseRequest.setReason("CANCELLED");

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(ResourceNotFoundException.class,
                        () -> service.confirm("RSV-MISSING", confirmRequest)),
                () -> assertThrows(ResourceNotFoundException.class,
                        () -> service.release("RSV-MISSING", releaseRequest)),
                () -> assertThrows(ResourceNotFoundException.class,
                        () -> service.expireIfDue("RSV-MISSING"))
        );
        // VERIFY
        verify(redemptionRepository, times(3)).findByReservationCode("RSV-MISSING");
        verifyNoInteractions(policyRepository, usageRepository, mapper);
    }

    @Test
    void lifecycleOperationsFailWhenPolicyLockCannotBeAcquiredForExistingReservation() {
        // TEST TYPE: NEGATIVE TEST - missing campaign policy invariant
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.expireIfDue("RSV-1"));
        // VERIFY
        verifyNoInteractions(usageRepository, mapper);
        verify(redemptionRepository, never()).findByReservationCodeForUpdate(anyString());
    }

    @Test
    void lifecycleOperationsFailWhenCustomerUsageRowIsMissing() {
        // TEST TYPE: NEGATIVE TEST - missing customer usage invariant
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class, () -> service.expireIfDue("RSV-1"));
        // VERIFY
        verify(redemptionRepository, never()).findByReservationCodeForUpdate(anyString());
        verify(redemptionRepository, never()).saveAndFlush(any());
        verifyNoInteractions(mapper);
    }

    @Test
    void lifecycleOperationsRejectWhenLockedReservationDisappears() {
        // TEST TYPE: NEGATIVE TEST - reservation disappeared between initial read and locked read
        // ARRANGE
        Redemption snapshot = Redemption.builder().reservationCode("RSV-1")
                .campaignCode("CMP-1").customerId("CUST-1").build();
        when(redemptionRepository.findByReservationCode("RSV-1")).thenReturn(Optional.of(snapshot));
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1"))
                .thenReturn(Optional.of(CampaignRedemptionPolicy.builder().campaignCode("CMP-1").build()));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-1"))
                .thenReturn(Optional.of(CustomerCampaignUsage.builder().campaignCode("CMP-1")
                        .customerId("CUST-1").build()));
        when(redemptionRepository.findByReservationCodeForUpdate("RSV-1")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(ResourceNotFoundException.class, () -> service.expireIfDue("RSV-1"));
        // VERIFY
        verify(redemptionRepository, never()).saveAndFlush(any());
        verifyNoInteractions(mapper);
    }
}