package com.flashcampaign.redemption.redemption.repository;

import com.flashcampaign.redemption.redemption.entity.Redemption;
import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Optional;

public interface RedemptionRepository
        extends JpaRepository<Redemption, Long> {

    Optional<Redemption> findByReservationCode(
            String reservationCode
    );

    Optional<Redemption> findByCustomerIdAndIdempotencyKey(
            String customerId,
            String idempotencyKey
    );

    Optional<Redemption> findByOrderReference(String orderReference);

    boolean existsByReservationCode(String reservationCode);

    /*
     * Locks a reservation while confirming or releasing it.
     * Prevents concurrent lifecycle updates to the same reservation.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT redemption
            FROM Redemption redemption
            WHERE redemption.reservationCode = :reservationCode
            """)
    Optional<Redemption> findByReservationCodeForUpdate(
            @Param("reservationCode") String reservationCode
    );

    /*
     * Retrieves expired reservations in pages.
     * The scheduler will process these records in controlled batches.
     */
    Page<Redemption> findAllByStatusAndExpiresAtLessThanEqual(
            RedemptionStatus status,
            LocalDateTime currentTime,
            Pageable pageable
    );
}