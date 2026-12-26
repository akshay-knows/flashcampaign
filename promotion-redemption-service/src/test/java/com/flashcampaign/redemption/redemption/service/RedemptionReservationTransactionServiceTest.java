package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.analytics.contract.RedemptionAnalyticsEventType;
import com.flashcampaign.redemption.analytics.outbox.service.RedemptionAnalyticsOutboxWriter;
import com.flashcampaign.redemption.common.exception.*;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.policy.entity.CampaignRedemptionPolicy;
import com.flashcampaign.redemption.policy.repository.CampaignRedemptionPolicyRepository;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.PolicyStatus;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.usage.entity.CustomerCampaignUsage;
import com.flashcampaign.redemption.usage.repository.CustomerCampaignUsageRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.math.BigDecimal;
import java.time.*;
import java.util.Optional;
import java.util.regex.Pattern;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionReservationTransactionServiceTest {

    @Mock private CampaignRedemptionPolicyRepository policyRepository;
    @Mock private CustomerCampaignUsageRepository usageRepository;
    @Mock private RedemptionRepository redemptionRepository;
    @Mock private RedemptionMapper mapper;
    @Mock private RedemptionAnalyticsOutboxWriter analyticsOutboxWriter;

    private final Clock fixedClock =
            Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);

    @Test
    void reserveCreatesReservationAndIncrementsBothReservedCounters() {
        // TEST TYPE: PRIMARY METHOD TEST - successful reservation
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        ReflectionTestUtils.setField(service, "reservationTtl", Duration.ofMinutes(10));
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId(" CUST-101 "); request.setPromoCode(" summer20 ");
        request.setCartReference(" CART-900 "); request.setCartAmount(new BigDecimal("2000.00"));
        request.setCurrency(" inr ");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode(" cmp-summer ");
        promotion.setCampaignId(101L); promotion.setCampaignName("Summer Sale");
        promotion.setPromoCode("SUMMER20");
        promotion.setOfferType(OfferType.PERCENTAGE); promotion.setDiscountValue(new BigDecimal("20"));
        promotion.setCurrency("INR"); promotion.setMinimumCartValue(new BigDecimal("500"));
        promotion.setMaximumDiscountAmount(new BigDecimal("500")); promotion.setOfferVersionNumber(3L);
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-SUMMER")
                .maxRedemptions(100).maxPerCustomer(3).reservedCount(4).confirmedCount(10)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-SUMMER")
                .customerId("CUST-101").reservedCount(1).confirmedCount(1).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-100"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-SUMMER")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-SUMMER", "CUST-101"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.saveAndFlush(any(Redemption.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-EXAMPLE")
                .status(RedemptionStatus.RESERVED).build();
        when(mapper.toResponse(any(Redemption.class))).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.reserve(request, "idem-100", "request-hash",
                promotion, new BigDecimal("400.00"));

        // ASSERT
        assertSame(expected, actual);
        assertEquals(5, policy.getReservedCount());
        assertEquals(10, policy.getConfirmedCount());
        assertEquals(2, usage.getReservedCount());
        assertEquals(1, usage.getConfirmedCount());
        ArgumentCaptor<Redemption> captor = ArgumentCaptor.forClass(Redemption.class);
        verify(redemptionRepository).saveAndFlush(captor.capture());
        Redemption saved = captor.getValue();
        assertAll(
                () -> assertTrue(Pattern.matches("RSV-[A-F0-9]{24}", saved.getReservationCode())),
                () -> assertEquals("idem-100", saved.getIdempotencyKey()),
                () -> assertEquals("request-hash", saved.getRequestHash()),
                () -> assertEquals("CUST-101", saved.getCustomerId()),
                () -> assertEquals("CMP-SUMMER", saved.getCampaignCode()),
                () -> assertEquals(101L, saved.getCampaignId()),
                () -> assertEquals("Summer Sale", saved.getCampaignName()),
                () -> assertEquals("SUMMER20", saved.getPromoCode()),
                () -> assertEquals("CART-900", saved.getCartReference()),
                () -> assertEquals(new BigDecimal("2000.00"), saved.getCartAmount()),
                () -> assertEquals(new BigDecimal("400.00"), saved.getDiscountAmount()),
                () -> assertEquals("INR", saved.getCurrency()),
                () -> assertEquals(3L, saved.getOfferVersionNumber()),
                () -> assertEquals(OfferType.PERCENTAGE, saved.getOfferType()),
                () -> assertEquals(RedemptionStatus.RESERVED, saved.getStatus()),
                () -> assertEquals(LocalDateTime.of(2027, 1, 1, 10, 10), saved.getExpiresAt())
        );

        verify(analyticsOutboxWriter).append(
                saved,
                RedemptionAnalyticsEventType.REDEMPTION_RESERVED,
                LocalDateTime.of(2027, 1, 1, 10, 0),
                null
        );

        // VERIFY
        InOrder order = inOrder(policyRepository, usageRepository, redemptionRepository);
        order.verify(policyRepository).findByCampaignCodeForUpdate("CMP-SUMMER");
        order.verify(usageRepository).createIfNotExists("CMP-SUMMER", "CUST-101");
        order.verify(usageRepository).findByCampaignCodeAndCustomerIdForUpdate("CMP-SUMMER", "CUST-101");
        order.verify(policyRepository).save(policy);
        order.verify(usageRepository).save(usage);
        order.verify(redemptionRepository).saveAndFlush(any(Redemption.class));
    }

    @Test
    void reserveReturnsExistingReservationForMatchingHashDuringTransactionalRecheck() {
        // TEST TYPE: EDGE-CASE TEST - idempotency race recheck
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        Redemption existing = Redemption.builder().customerId("CUST-101")
                .requestHash("same-hash").reservationCode("RSV-ORIGINAL").build();
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-ORIGINAL").build();
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-100"))
                .thenReturn(Optional.of(existing));
        when(mapper.toResponse(existing)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.reserve(request, "idem-100", "same-hash", promotion, BigDecimal.ONE);

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(mapper).toResponse(existing);
        verifyNoInteractions(policyRepository, usageRepository);
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsSameIdempotencyKeyWithDifferentHash() {
        // TEST TYPE: NEGATIVE TEST - idempotency conflict
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        Redemption existing = Redemption.builder().customerId("CUST-101")
                .requestHash("original-hash").reservationCode("RSV-ORIGINAL").build();
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-100"))
                .thenReturn(Optional.of(existing));

        // ACT
        // ASSERT
        assertThrows(IdempotencyConflictException.class, () -> service.reserve(request, "idem-100",
                "different-hash", promotion, BigDecimal.ONE));
        // VERIFY
        verifyNoInteractions(policyRepository, usageRepository, mapper);
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsWhenPolicyIsMissingOrInactive() {
        // TEST TYPE: NEGATIVE TESTS - missing policy and inactive policy
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse missingPromotion = new PromotionDetailsResponse();
        missingPromotion.setCampaignCode("CMP-MISSING");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-MISSING")).thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(ResourceNotFoundException.class,
                () -> service.reserve(request, "idem-1", "hash", missingPromotion, BigDecimal.ONE));

        // ARRANGE - inactive policy
        PromotionDetailsResponse inactivePromotion = new PromotionDetailsResponse();
        inactivePromotion.setCampaignCode("CMP-INACTIVE");
        CampaignRedemptionPolicy inactive = CampaignRedemptionPolicy.builder().campaignCode("CMP-INACTIVE")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.INACTIVE).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-2"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-INACTIVE")).thenReturn(Optional.of(inactive));

        // ACT
        // ASSERT
        assertThrows(RedemptionConflictException.class,
                () -> service.reserve(request, "idem-2", "hash", inactivePromotion, BigDecimal.ONE));

        // VERIFY
        verifyNoInteractions(usageRepository, mapper);
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsWhenCampaignWideCapacityIsAlreadyAllocated() {
        // TEST TYPE: NEGATIVE / BOUNDARY TEST - campaign limit reached
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(6).confirmedCount(4)
                .status(PolicyStatus.ACTIVE).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE));
        // VERIFY
        verifyNoInteractions(usageRepository);
        verify(policyRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsWhenCustomerSpecificCapacityIsAlreadyAllocated() {
        // TEST TYPE: NEGATIVE / BOUNDARY TEST - per-customer limit reached
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(100).maxPerCustomer(2).reservedCount(10).confirmedCount(20)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-101").reservedCount(1).confirmedCount(1).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-101"))
                .thenReturn(Optional.of(usage));

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE));
        // VERIFY
        verify(usageRepository).createIfNotExists("CMP-1", "CUST-101");
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsWhenUsageRowCannotBeFoundAfterInitializationAttempt() {
        // TEST TYPE: NEGATIVE TEST - usage row missing after create-if-absent
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-101"))
                .thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertThrows(IllegalStateException.class,
                () -> service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE));
        // VERIFY
        verify(usageRepository).createIfNotExists("CMP-1", "CUST-101");
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveRejectsNullZeroAndNegativeConfiguredTtl() {
        // TEST TYPE: NEGATIVE / CONFIGURATION EDGE TEST
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-101").reservedCount(0).confirmedCount(0).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-101"))
                .thenReturn(Optional.of(usage));

        // ACT
        // ASSERT
        for (Duration invalidTtl : new Duration[]{null, Duration.ZERO, Duration.ofSeconds(-1)}) {
            RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                    policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
            ReflectionTestUtils.setField(service, "reservationTtl", invalidTtl);
            assertThrows(IllegalStateException.class,
                    () -> service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE));
        }
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }

    @Test
    void reserveCapsExpiryAtCampaignEndRatherThanOutlivingCampaign() {
        // TEST TYPE: EDGE-CASE TEST - reservation TTL exceeds campaign remaining duration
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        ReflectionTestUtils.setField(service, "reservationTtl", Duration.ofMinutes(10));
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-1");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 10, 5));
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-101").reservedCount(0).confirmedCount(0).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-101"))
                .thenReturn(Optional.of(usage));
        when(redemptionRepository.saveAndFlush(any(Redemption.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(mapper.toResponse(any(Redemption.class))).thenReturn(RedemptionResponse.builder().build());

        // ACT
        service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE);

        // ASSERT
        ArgumentCaptor<Redemption> captor = ArgumentCaptor.forClass(Redemption.class);
        verify(redemptionRepository).saveAndFlush(captor.capture());
        assertEquals(LocalDateTime.of(2027, 1, 1, 10, 5), captor.getValue().getExpiresAt());
        // VERIFY
        verify(mapper).toResponse(captor.getValue());
    }

    @Test
    void reserveRejectsWhenCampaignEndIsAtCurrentInstant() {
        // TEST TYPE: NEGATIVE / TIME-BOUNDARY TEST
        // ARRANGE
        RedemptionReservationTransactionService service = new RedemptionReservationTransactionService(
                policyRepository, usageRepository, redemptionRepository, mapper, analyticsOutboxWriter, fixedClock);
        ReflectionTestUtils.setField(service, "reservationTtl", Duration.ofMinutes(10));
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-101");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 10, 0));
        CampaignRedemptionPolicy policy = CampaignRedemptionPolicy.builder().campaignCode("CMP-1")
                .maxRedemptions(10).maxPerCustomer(2).reservedCount(0).confirmedCount(0)
                .status(PolicyStatus.ACTIVE).build();
        CustomerCampaignUsage usage = CustomerCampaignUsage.builder().campaignCode("CMP-1")
                .customerId("CUST-101").reservedCount(0).confirmedCount(0).build();
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-101", "idem-1"))
                .thenReturn(Optional.empty());
        when(policyRepository.findByCampaignCodeForUpdate("CMP-1")).thenReturn(Optional.of(policy));
        when(usageRepository.findByCampaignCodeAndCustomerIdForUpdate("CMP-1", "CUST-101"))
                .thenReturn(Optional.of(usage));

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> service.reserve(request, "idem-1", "hash", promotion, BigDecimal.ONE));
        // VERIFY
        verify(policyRepository, never()).save(any());
        verify(usageRepository, never()).save(any());
        verify(redemptionRepository, never()).saveAndFlush(any());
    }
}