package com.flashcampaign.redemption.redemption.repository;

import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.OfferType;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

@DataJpaTest
@ActiveProfiles("test")
class RedemptionRepositoryTest {

    @Autowired
    private RedemptionRepository repository;

    @Test
    void findByReservationCodeReturnsMatchingReservation() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Redemption saved = repository.saveAndFlush(Redemption.builder()
                .reservationCode("RSV-FIND-1")
                .idempotencyKey("IDEM-FIND-1")
                .requestHash("a".repeat(64))
                .customerId("CUST-1")
                .campaignCode("CMP-1")
                .promoCode("SAVE20")
                .cartReference("CART-1")
                .cartAmount(new BigDecimal("1000.00"))
                .discountAmount(new BigDecimal("200.00"))
                .currency("INR")
                .offerVersionNumber(1L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20.00"))
                .minimumCartValue(new BigDecimal("100.00"))
                .maximumDiscountAmount(new BigDecimal("300.00"))
                .status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10))
                .build());

        // ACT
        var result = repository.findByReservationCode("RSV-FIND-1");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(result.get().getCustomerId()).isEqualTo("CUST-1");
        assertThat(result.get().getCampaignCode()).isEqualTo("CMP-1");
        // VERIFY
        // The persisted reservation is returned by its unique reservation code.
    }

    @Test
    void findByReservationCodeAndCustomerIdRequiresBothValuesToMatch() {
        // TEST TYPE: PRIMARY AND NEGATIVE REPOSITORY TEST
        // ARRANGE
        repository.saveAndFlush(Redemption.builder()
                .reservationCode("RSV-CUSTOMER-1")
                .idempotencyKey("IDEM-CUSTOMER-1")
                .requestHash("b".repeat(64))
                .customerId("CUST-1")
                .campaignCode("CMP-1")
                .promoCode("SAVE20")
                .cartReference("CART-1")
                .cartAmount(new BigDecimal("500.00"))
                .discountAmount(new BigDecimal("50.00"))
                .currency("INR")
                .offerVersionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("50.00"))
                .minimumCartValue(new BigDecimal("100.00"))
                .status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10))
                .build());

        // ACT
        var correctCustomer = repository.findByReservationCodeAndCustomerId("RSV-CUSTOMER-1", "CUST-1");
        var incorrectCustomer = repository.findByReservationCodeAndCustomerId("RSV-CUSTOMER-1", "CUST-2");

        // ASSERT
        assertThat(correctCustomer).isPresent();
        assertThat(incorrectCustomer).isEmpty();
        // VERIFY
        // A reservation cannot be retrieved by another customer's identifier.
    }

    @Test
    void findByCustomerIdAndIdempotencyKeyReturnsOnlyTheMatchingCustomerKeyPair() {
        // TEST TYPE: PRIMARY REPOSITORY TEST
        // ARRANGE
        Redemption saved = repository.saveAndFlush(Redemption.builder()
                .reservationCode("RSV-IDEM-1")
                .idempotencyKey("CHECKOUT-1")
                .requestHash("c".repeat(64))
                .customerId("CUST-1")
                .campaignCode("CMP-1")
                .promoCode("SAVE20")
                .cartReference("CART-1")
                .cartAmount(new BigDecimal("500.00"))
                .discountAmount(new BigDecimal("50.00"))
                .currency("INR")
                .offerVersionNumber(2L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("50.00"))
                .minimumCartValue(new BigDecimal("100.00"))
                .status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10))
                .build());

        // ACT
        var result = repository.findByCustomerIdAndIdempotencyKey("CUST-1", "CHECKOUT-1");
        var otherCustomer = repository.findByCustomerIdAndIdempotencyKey("CUST-2", "CHECKOUT-1");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        assertThat(otherCustomer).isEmpty();
        // VERIFY
        // Idempotency lookup is scoped by both customer and key.
    }

    @Test
    void findByReservationCodeForUpdateReturnsLockedReservation() {
        // TEST TYPE: REPOSITORY LOCK-QUERY TEST
        // ARRANGE
        Redemption saved = repository.saveAndFlush(Redemption.builder()
                .reservationCode("RSV-LOCK-1")
                .idempotencyKey("IDEM-LOCK-1")
                .requestHash("d".repeat(64))
                .customerId("CUST-1")
                .campaignCode("CMP-1")
                .promoCode("SAVE20")
                .cartReference("CART-1")
                .cartAmount(new BigDecimal("500.00"))
                .discountAmount(new BigDecimal("50.00"))
                .currency("INR")
                .offerVersionNumber(1L)
                .offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("50.00"))
                .minimumCartValue(new BigDecimal("100.00"))
                .status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10))
                .build());

        // ACT
        var result = repository.findByReservationCodeForUpdate("RSV-LOCK-1");

        // ASSERT
        assertThat(result).isPresent();
        assertThat(result.get().getId()).isEqualTo(saved.getId());
        // VERIFY
        // The pessimistic-lock query returns the matching row inside the active test transaction.
    }

    @Test
    void findExpiredReservationCodesFiltersStatusExpiryAndSortsOldestFirstWithPagination() {
        // TEST TYPE: REPOSITORY QUERY TEST - filters, order and page limit
        // ARRANGE
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        repository.saveAllAndFlush(List.of(
                Redemption.builder()
                        .reservationCode("RSV-EXPIRED-2").idempotencyKey("IDEM-EXPIRED-2")
                        .requestHash("e".repeat(64)).customerId("CUST-2").campaignCode("CMP-1")
                        .promoCode("SAVE20").cartReference("CART-2")
                        .cartAmount(new BigDecimal("500.00")).discountAmount(new BigDecimal("50.00"))
                        .currency("INR").offerVersionNumber(1L).offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                        .status(RedemptionStatus.RESERVED)
                        .expiresAt(LocalDateTime.of(2027, 1, 1, 9, 30)).build(),
                Redemption.builder()
                        .reservationCode("RSV-EXPIRED-1").idempotencyKey("IDEM-EXPIRED-1")
                        .requestHash("f".repeat(64)).customerId("CUST-1").campaignCode("CMP-1")
                        .promoCode("SAVE20").cartReference("CART-1")
                        .cartAmount(new BigDecimal("500.00")).discountAmount(new BigDecimal("50.00"))
                        .currency("INR").offerVersionNumber(1L).offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                        .status(RedemptionStatus.RESERVED)
                        .expiresAt(LocalDateTime.of(2027, 1, 1, 9, 0)).build(),
                Redemption.builder()
                        .reservationCode("RSV-FUTURE").idempotencyKey("IDEM-FUTURE")
                        .requestHash("1".repeat(64)).customerId("CUST-3").campaignCode("CMP-1")
                        .promoCode("SAVE20").cartReference("CART-3")
                        .cartAmount(new BigDecimal("500.00")).discountAmount(new BigDecimal("50.00"))
                        .currency("INR").offerVersionNumber(1L).offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                        .status(RedemptionStatus.RESERVED)
                        .expiresAt(LocalDateTime.of(2027, 1, 1, 11, 0)).build(),
                Redemption.builder()
                        .reservationCode("RSV-CONFIRMED").idempotencyKey("IDEM-CONFIRMED")
                        .requestHash("2".repeat(64)).customerId("CUST-4").campaignCode("CMP-1")
                        .promoCode("SAVE20").cartReference("CART-4")
                        .cartAmount(new BigDecimal("500.00")).discountAmount(new BigDecimal("50.00"))
                        .currency("INR").offerVersionNumber(1L).offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                        .status(RedemptionStatus.CONFIRMED)
                        .expiresAt(LocalDateTime.of(2027, 1, 1, 8, 0)).build()
        ));

        // ACT
        List<String> firstPage = repository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 1));
        List<String> secondPage = repository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(1, 1));
        List<String> allExpired = repository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 10));

        // ASSERT
        assertThat(firstPage).containsExactly("RSV-EXPIRED-1");
        assertThat(secondPage).containsExactly("RSV-EXPIRED-2");
        assertThat(allExpired).containsExactly("RSV-EXPIRED-1", "RSV-EXPIRED-2");
        // VERIFY
        // The query excludes future and non-RESERVED rows, orders oldest first, and respects Pageable.
    }

    @Test
    void reservationCodeAndCustomerIdempotencyKeyUniqueConstraintsRejectDuplicates() {
        // TEST TYPE: NEGATIVE REPOSITORY TEST - database uniqueness constraints
        // ARRANGE
        repository.saveAndFlush(Redemption.builder()
                .reservationCode("RSV-UNIQUE")
                .idempotencyKey("IDEM-UNIQUE")
                .requestHash("3".repeat(64))
                .customerId("CUST-1").campaignCode("CMP-1").promoCode("SAVE20")
                .cartReference("CART-1").cartAmount(new BigDecimal("500.00"))
                .discountAmount(new BigDecimal("50.00")).currency("INR")
                .offerVersionNumber(1L).offerType(OfferType.FLAT)
                .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                .status(RedemptionStatus.RESERVED)
                .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build());

        // ACT
        // ASSERT
        assertThrows(DataIntegrityViolationException.class,
                () -> repository.saveAndFlush(Redemption.builder()
                        .reservationCode("RSV-UNIQUE-2")
                        .idempotencyKey("IDEM-UNIQUE")
                        .requestHash("4".repeat(64))
                        .customerId("CUST-1").campaignCode("CMP-1").promoCode("SAVE20")
                        .cartReference("CART-2").cartAmount(new BigDecimal("500.00"))
                        .discountAmount(new BigDecimal("50.00")).currency("INR")
                        .offerVersionNumber(1L).offerType(OfferType.FLAT)
                        .discountValue(new BigDecimal("50.00")).minimumCartValue(new BigDecimal("100.00"))
                        .status(RedemptionStatus.RESERVED)
                        .expiresAt(LocalDateTime.of(2027, 1, 1, 10, 10)).build()));
        // VERIFY
        // The unique key on (customer_id, idempotency_key) prevents duplicate reservations for that customer.
    }
}