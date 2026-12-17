package com.flashcampaign.redemption.redemption.service;

import com.flashcampaign.redemption.common.exception.IdempotencyConflictException;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.mapper.RedemptionMapper;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.integration.catalog.client.PromotionCatalogClient;
import com.flashcampaign.redemption.integration.catalog.dto.PromotionDetailsResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionServiceImplTest {

    @Mock
    private PromotionCatalogClient catalogClient;

    @Mock
    private DiscountCalculationService discountCalculator;

    @Mock
    private RedemptionRequestHasher requestHasher;

    @Mock
    private RedemptionReservationTransactionService reservationTransactionService;

    @Mock
    private RedemptionLifecycleTransactionService lifecycleService;

    @Mock
    private RedemptionRepository redemptionRepository;

    @Mock
    private RedemptionMapper mapper;

    @InjectMocks
    private RedemptionServiceImpl service;

    @Test
    void reserveRedemptionReturnsExistingRecordForMatchingIdempotentRetryWithoutCatalogCall() {
        // Arrange
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId(" CUST-1 ");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-1");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");
        Redemption existing = Redemption.builder().customerId("CUST-1")
                .idempotencyKey("checkout-1").requestHash("hash-1")
                .reservationCode("RSV-1").status(RedemptionStatus.RESERVED).build();
        RedemptionResponse expected = RedemptionResponse.builder().reservationCode("RSV-1").build();
        when(requestHasher.generateHash(request)).thenReturn("hash-1");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1"))
                .thenReturn(Optional.of(existing));
        when(mapper.toResponse(existing)).thenReturn(expected);

        // Act
        RedemptionResponse actual = service.reserveRedemption(request, " checkout-1 ");

        // Assert / Verify
        assertSame(expected, actual);
        verify(mapper).toResponse(existing);
        verifyNoInteractions(catalogClient, discountCalculator, reservationTransactionService);
    }

    @Test
    void reserveRedemptionRejectsSameIdempotencyKeyWithDifferentRequestHash() {
        // Arrange
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-1");
        request.setCartAmount(new BigDecimal("100.00"));
        request.setCurrency("INR");
        Redemption existing = Redemption.builder().customerId("CUST-1")
                .idempotencyKey("checkout-1").requestHash("original-hash")
                .reservationCode("RSV-1").build();
        when(requestHasher.generateHash(request)).thenReturn("different-hash");
        when(redemptionRepository.findByCustomerIdAndIdempotencyKey("CUST-1", "checkout-1"))
                .thenReturn(Optional.of(existing));

        // Act / Assert
        assertThrows(IdempotencyConflictException.class,
                () -> service.reserveRedemption(request, "checkout-1"));
        verifyNoInteractions(catalogClient, discountCalculator, reservationTransactionService);
        verifyNoInteractions(mapper);
    }

    @Test
    void reserveRedemptionRejectsMissingOrOversizedIdempotencyKey() {
        // Arrange
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");

        // Act / Assert
        assertThrows(IllegalArgumentException.class, () -> service.reserveRedemption(request, null));
        assertThrows(IllegalArgumentException.class,
                () -> service.reserveRedemption(request, "x".repeat(101)));
        verifyNoInteractions(requestHasher, redemptionRepository, catalogClient,
                discountCalculator, reservationTransactionService);
    }

    @Test
    void getReservationRejectsBlankIdentifiersBeforeDatabaseLookup() {
        // Arrange
        String reservationCode = " ";
        String customerId = "CUST-1";

        // Act / Assert
        assertThrows(IllegalArgumentException.class,
                () -> service.getReservation(reservationCode, customerId));
        verifyNoInteractions(redemptionRepository, mapper);
    }
}