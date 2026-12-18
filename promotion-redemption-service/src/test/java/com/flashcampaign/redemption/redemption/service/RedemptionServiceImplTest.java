package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.CatalogServiceUnavailableException;
import com.flashcampaign.redemption.common.exception.IdempotencyConflictException;
import com.flashcampaign.redemption.common.exception.PromotionEligibilityException;
import com.flashcampaign.redemption.common.exception.ResourceNotFoundException;
import com.flashcampaign.redemption.integration.catalog.client.PromotionCatalogClient;
import com.flashcampaign.redemption.integration.catalog.dto.CatalogCampaignStatus;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionServiceImplTest {

    @Mock private PromotionCatalogClient catalogClient;
    @Mock private DiscountCalculationService discountCalculator;
    @Mock private RedemptionRequestHasher requestHasher;
    @Mock private RedemptionReservationTransactionService reservationTransactionService;
    @Mock private RedemptionLifecycleTransactionService lifecycleService;
    @Mock private RedemptionRepository redemptionRepository;
    @Mock private RedemptionMapper mapper;

    private final Clock clock = Clock.fixed(
            Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
    private RedemptionServiceImpl service;

    @BeforeEach
    void setUp() {
        // Arrange common dependencies. Every business request and response remains inline per test.
        service = new RedemptionServiceImpl(catalogClient, discountCalculator, requestHasher,
                reservationTransactionService, lifecycleService, redemptionRepository, mapper, clock);
    }

    @Test
    void reserveRedemptionFetchesPromotionCalculatesDiscountAndDelegatesReservation() {
        // TEST TYPE: PRIMARY METHOD TEST - successful reservation
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId(" CUST-1 "); request.setPromoCode(" summer20 ");
        request.setCartReference(" CART-1 "); request.setCartAmount(new BigDecimal("2000.00"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-SUMMER"); promotion.setPromoCode("SUMMER20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(2L); promotion.setOfferType(OfferType.PERCENTAGE);
        promotion.setDiscountValue(new BigDecimal("20")); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(new BigDecimal("500"));
        when(requestHasher.generateHash(request)).thenReturn("request-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SUMMER20")).thenReturn(promotion);
        when(discountCalculator.calculateDiscount(
                promotion, new BigDecimal("2000.00"), "INR")).thenReturn(new BigDecimal("400.00"));
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(reservationTransactionService.reserve(request, "checkout-1", "request-hash",
                promotion, new BigDecimal("400.00"))).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.reserveRedemption(request, " checkout-1 ");

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(requestHasher).generateHash(request);
        verify(redemptionRepository).findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1");
        verify(catalogClient).getPromotionDetails("SUMMER20");
        verify(discountCalculator).calculateDiscount(promotion, new BigDecimal("2000.00"), "INR");
        verify(reservationTransactionService).reserve(
                request, "checkout-1", "request-hash", promotion, new BigDecimal("400.00"));
        verifyNoInteractions(lifecycleService, mapper);
    }

    @Test
    void reserveRedemptionReturnsExistingReservationForMatchingIdempotencyRetryWithoutCatalogCall() {
        // TEST TYPE: EDGE-CASE TEST - fast idempotency path
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId(" CUST-1 "); request.setPromoCode("SAVE20");
        request.setCartReference("CART-1"); request.setCartAmount(new BigDecimal("100"));
        request.setCurrency("INR");
        Redemption existing = Redemption.builder().customerId("CUST-1")
                .idempotencyKey("checkout-1").requestHash("request-hash")
                .reservationCode("RSV-1").status(RedemptionStatus.RESERVED).build();
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(requestHasher.generateHash(request)).thenReturn("request-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1"))
                .thenReturn(Optional.of(existing));
        when(mapper.toResponse(existing)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.reserveRedemption(request, "checkout-1");

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(mapper).toResponse(existing);
        verifyNoInteractions(catalogClient, discountCalculator, reservationTransactionService, lifecycleService);
    }

    @Test
    void reserveRedemptionRejectsIdempotencyKeyReuseWithDifferentRequestHash() {
        // TEST TYPE: NEGATIVE TEST - idempotency conflict
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");
        Redemption existing = Redemption.builder().customerId("CUST-1")
                .requestHash("original-hash").reservationCode("RSV-1").build();
        when(requestHasher.generateHash(request)).thenReturn("different-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1"))
                .thenReturn(Optional.of(existing));

        // ACT
        // ASSERT
        assertThrows(IdempotencyConflictException.class,
                () -> service.reserveRedemption(request, "checkout-1"));
        // VERIFY
        verifyNoInteractions(catalogClient, discountCalculator, reservationTransactionService,
                lifecycleService, mapper);
    }

    @Test
    void reserveRedemptionRejectsMissingBlankAndOverLengthIdempotencyKeysBeforeLookup() {
        // TEST TYPE: NEGATIVE / BOUNDARY TEST - Idempotency-Key validation
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.reserveRedemption(request, null)),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.reserveRedemption(request, "  ")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.reserveRedemption(request, "x".repeat(101)))
        );
        // VERIFY
        verifyNoInteractions(requestHasher, redemptionRepository, catalogClient,
                discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsWhenCatalogReturnsNoPromotion() {
        // TEST TYPE: NEGATIVE TEST - promotion not found / empty catalog result
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(null);

        // ACT
        // ASSERT
        assertThrows(CatalogServiceUnavailableException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verify(catalogClient).getPromotionDetails("SAVE20");
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsIncompleteCatalogPromotionContract() {
        // TEST TYPE: NEGATIVE TEST - incomplete data returned by Catalog
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        PromotionDetailsResponse incomplete = new PromotionDetailsResponse();
        incomplete.setPromoCode("SAVE20");
        incomplete.setStatus(CatalogCampaignStatus.ACTIVE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(incomplete);

        // ACT
        // ASSERT
        assertThrows(CatalogServiceUnavailableException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsCatalogPromoCodeMismatch() {
        // TEST TYPE: NEGATIVE TEST - catalog response does not match requested promo code
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("OTHER");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsPromotionThatIsNotActive() {
        // TEST TYPE: NEGATIVE TEST - inactive promotion
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.INACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);

        // ACT
        // ASSERT
        assertThrows(PromotionEligibilityException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsPromotionBeforeItsStartTimeAndAfterItsEndTime() {
        // TEST TYPE: NEGATIVE / TIME-BOUNDARY TEST
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 10, 1));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20"))
                .thenReturn(promotion)
                .thenAnswer(invocation -> {
                    promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
                    promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 9, 59));
                    return promotion;
                });

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> service.reserveRedemption(request, "key")),
                () -> assertThrows(PromotionEligibilityException.class,
                        () -> service.reserveRedemption(request, "key"))
        );
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionAcceptsPromotionAtExactStartAndEndBoundaries() {
        // TEST TYPE: EDGE-CASE TEST - both campaign availability boundaries are inclusive
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        request.setCartReference("CART-1"); request.setCartAmount(new BigDecimal("10.00"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 10, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 10, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);
        when(discountCalculator.calculateDiscount(promotion, new BigDecimal("10.00"), "INR"))
                .thenReturn(BigDecimal.ONE);
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(reservationTransactionService.reserve(request, "key", "hash", promotion, BigDecimal.ONE))
                .thenReturn(expected);

        // ACT
        RedemptionResponse response = service.reserveRedemption(request, "key");

        // ASSERT
        assertSame(expected, response);
        assertEquals("RSV-1", response.getReservationCode());
        // VERIFY
        verify(discountCalculator).calculateDiscount(promotion, new BigDecimal("10.00"), "INR");
        verify(reservationTransactionService).reserve(request, "key", "hash", promotion, BigDecimal.ONE);
    }

    @Test
    void reserveRedemptionTranslatesCatalogNotFoundToResourceNotFound() {
        // TEST TYPE: NEGATIVE TEST - Catalog 404
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        FeignException.NotFound notFound = mock(FeignException.NotFound.class);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenThrow(notFound);

        // ACT
        // ASSERT
        assertThrows(ResourceNotFoundException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionTranslatesCatalogServerFailureToServiceUnavailable() {
        // TEST TYPE: NEGATIVE TEST - Catalog 5xx / transport failure
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        FeignException catalogFailure = mock(FeignException.class);
        when(catalogFailure.status()).thenReturn(503);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenThrow(catalogFailure);

        // ACT
        // ASSERT
        assertThrows(CatalogServiceUnavailableException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionReturnsConcurrentWinningReservationWhenUniqueConstraintCollides() {
        // TEST TYPE: EDGE-CASE TEST - concurrent duplicate request, same payload
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        request.setCartReference("CART-1"); request.setCartAmount(new BigDecimal("100"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("same-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty(), Optional.of(Redemption.builder().customerId("CUST-1")
                        .requestHash("same-hash").reservationCode("RSV-WINNER").build()));
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);
        when(discountCalculator.calculateDiscount(promotion, new BigDecimal("100"), "INR"))
                .thenReturn(BigDecimal.TEN);
        when(reservationTransactionService.reserve(request, "key", "same-hash", promotion, BigDecimal.TEN))
                .thenThrow(new DataIntegrityViolationException("unique key collision"));
        when(mapper.toResponse(any(Redemption.class)))
                .thenReturn(RedemptionResponse.builder().reservationCode("RSV-WINNER").build());

        // ACT
        RedemptionResponse response = service.reserveRedemption(request, "key");

        // ASSERT
        assertEquals("RSV-WINNER", response.getReservationCode());
        // VERIFY
        verify(redemptionRepository, times(2)).findByCustomerIdAndIdempotencyKey("CUST-1", "key");
        verify(mapper).toResponse(argThat(item -> "RSV-WINNER".equals(item.getReservationCode())));
    }

    @Test
    void reserveRedemptionRethrowsUniqueConstraintFailureWhenNoConcurrentWinnerExists() {
        // TEST TYPE: NEGATIVE / CONCURRENCY TEST - collision without a committed winning row
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        request.setCartReference("CART-1"); request.setCartAmount(new BigDecimal("100"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);
        when(discountCalculator.calculateDiscount(promotion, new BigDecimal("100"), "INR"))
                .thenReturn(BigDecimal.TEN);
        DataIntegrityViolationException collision = new DataIntegrityViolationException("collision");
        when(reservationTransactionService.reserve(request, "key", "hash", promotion, BigDecimal.TEN))
                .thenThrow(collision);

        // ACT
        // ASSERT
        assertSame(collision, assertThrows(DataIntegrityViolationException.class,
                () -> service.reserveRedemption(request, "key")));
        // VERIFY
        verify(redemptionRepository, times(2)).findByCustomerIdAndIdempotencyKey("CUST-1", "key");
        verifyNoInteractions(mapper);
    }

    @Test
    void reserveRedemptionRejectsConcurrentWinnerWithDifferentRequestHash() {
        // TEST TYPE: NEGATIVE / CONCURRENCY TEST - same key but different payload won concurrently
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1"); request.setPromoCode("SAVE20");
        request.setCartReference("CART-1"); request.setCartAmount(new BigDecimal("100"));
        request.setCurrency("INR");
        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1"); promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L); promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN); promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);
        when(requestHasher.generateHash(request)).thenReturn("this-request-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty(), Optional.of(Redemption.builder().customerId("CUST-1")
                        .requestHash("other-hash").reservationCode("RSV-OTHER").build()));
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);
        when(discountCalculator.calculateDiscount(promotion, new BigDecimal("100"), "INR"))
                .thenReturn(BigDecimal.TEN);
        when(reservationTransactionService.reserve(request, "key", "this-request-hash",
                promotion, BigDecimal.TEN)).thenThrow(new DataIntegrityViolationException("collision"));

        // ACT
        // ASSERT
        assertThrows(IdempotencyConflictException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verify(redemptionRepository, times(2)).findByCustomerIdAndIdempotencyKey("CUST-1", "key");
        verifyNoInteractions(mapper);
    }

    @Test
    void getReservationReturnsMappedReservationForMatchingCustomer() {
        // TEST TYPE: PRIMARY METHOD TEST - read reservation
        // ARRANGE
        Redemption redemption = Redemption.builder().reservationCode("RSV-1").customerId("CUST-1").build();
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(redemptionRepository.findByReservationCodeAndCustomerId("RSV-1", "CUST-1"))
                .thenReturn(Optional.of(redemption));
        when(mapper.toResponse(redemption)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.getReservation(" RSV-1 ", " CUST-1 ");

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(redemptionRepository).findByReservationCodeAndCustomerId("RSV-1", "CUST-1");
        verify(mapper).toResponse(redemption);
    }

    @Test
    void getReservationRejectsBlankOrMissingReservationAndCustomerIdentifiers() {
        // TEST TYPE: NEGATIVE TEST - required query/path values
        // ARRANGE
        when(redemptionRepository.findByReservationCodeAndCustomerId("RSV-MISSING", "CUST-1"))
                .thenReturn(Optional.empty());

        // ACT
        // ASSERT
        assertAll(
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.getReservation(" ", "CUST-1")),
                () -> assertThrows(IllegalArgumentException.class,
                        () -> service.getReservation("RSV-1", null)),
                () -> assertThrows(ResourceNotFoundException.class,
                        () -> service.getReservation("RSV-MISSING", "CUST-1"))
        );
        // VERIFY
        verify(redemptionRepository).findByReservationCodeAndCustomerId("RSV-MISSING", "CUST-1");
        verifyNoInteractions(mapper);
    }

    @Test
    void confirmRedemptionDelegatesToLifecycleService() {
        // TEST TYPE: DELEGATION TEST
        // ARRANGE
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-1");
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(lifecycleService.confirm("RSV-1", request)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.confirmRedemption("RSV-1", request);

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(lifecycleService).confirm("RSV-1", request);
        verifyNoInteractions(redemptionRepository, mapper);
    }

    @Test
    void releaseRedemptionDelegatesToLifecycleService() {
        // TEST TYPE: DELEGATION TEST
        // ARRANGE
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("ORDER_CANCELLED");
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(lifecycleService.release("RSV-1", request)).thenReturn(expected);

        // ACT
        RedemptionResponse actual = service.releaseRedemption("RSV-1", request);

        // ASSERT
        assertSame(expected, actual);
        // VERIFY
        verify(lifecycleService).release("RSV-1", request);
        verifyNoInteractions(redemptionRepository, mapper);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "campaignCode", "promoCode", "status", "startAt", "endAt",
            "offerVersionNumber", "offerType", "discountValue", "currency", "minimumCartValue"
    })
    void reserveRedemptionRejectsPromotionWhenEachRequiredCatalogFieldIsMissing(String missingField) {
        // TEST TYPE: PARAMETERIZED NEGATIVE TEST - each required Catalog contract field
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-1");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");

        PromotionDetailsResponse promotion = new PromotionDetailsResponse();
        promotion.setCampaignCode("CMP-1");
        promotion.setPromoCode("SAVE20");
        promotion.setStatus(CatalogCampaignStatus.ACTIVE);
        promotion.setStartAt(LocalDateTime.of(2027, 1, 1, 9, 0));
        promotion.setEndAt(LocalDateTime.of(2027, 1, 1, 11, 0));
        promotion.setOfferVersionNumber(1L);
        promotion.setOfferType(OfferType.FLAT);
        promotion.setDiscountValue(BigDecimal.TEN);
        promotion.setCurrency("INR");
        promotion.setMinimumCartValue(BigDecimal.ONE);

        switch (missingField) {
            case "campaignCode" -> promotion.setCampaignCode(null);
            case "promoCode" -> promotion.setPromoCode(null);
            case "status" -> promotion.setStatus(null);
            case "startAt" -> promotion.setStartAt(null);
            case "endAt" -> promotion.setEndAt(null);
            case "offerVersionNumber" -> promotion.setOfferVersionNumber(null);
            case "offerType" -> promotion.setOfferType(null);
            case "discountValue" -> promotion.setDiscountValue(null);
            case "currency" -> promotion.setCurrency(null);
            case "minimumCartValue" -> promotion.setMinimumCartValue(null);
            default -> fail("Unexpected field name: " + missingField);
        }

        when(requestHasher.generateHash(request)).thenReturn("hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "key"))
                .thenReturn(Optional.empty());
        when(catalogClient.getPromotionDetails("SAVE20")).thenReturn(promotion);

        // ACT
        // ASSERT
        assertThrows(CatalogServiceUnavailableException.class,
                () -> service.reserveRedemption(request, "key"));
        // VERIFY
        verify(catalogClient).getPromotionDetails("SAVE20");
        verifyNoInteractions(discountCalculator, reservationTransactionService);
    }

}
