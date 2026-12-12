package com.flashcampaign.redemption.redemption.repository;

import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RedemptionRepository extends JpaRepository<Redemption, Long> {

    Optional<Redemption> findByReservationCode(String reservationCode);

    Optional<Redemption> findByReservationCodeAndCustomerId(
            String reservationCode, String customerId);

    Optional<Redemption> findByCustomerIdAndIdempotencyKey(
            String customerId, String idempotencyKey);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT redemption
            FROM Redemption redemption
            WHERE redemption.reservationCode = :reservationCode
            """)
    Optional<Redemption> findByReservationCodeForUpdate(
            @Param("reservationCode") String reservationCode);

    @Query("""
            SELECT redemption.reservationCode
            FROM Redemption redemption
            WHERE redemption.status = :status
              AND redemption.expiresAt <= :now
            ORDER BY redemption.expiresAt ASC
            """)
    List<String> findExpiredReservationCodes(
            @Param("status") RedemptionStatus status,
            @Param("now") LocalDateTime now,
            Pageable pageable);
}
