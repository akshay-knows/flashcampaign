package com.flashcampaign.redemption.scheduler;

import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.redemption.service.RedemptionLifecycleTransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RedemptionExpirySchedulerTest {

    @Mock
    private RedemptionRepository redemptionRepository;

    @Mock
    private RedemptionLifecycleTransactionService lifecycleService;

    @Test
    void expireReservationsQueriesRepositoryAndDoesNothingWhenNoCandidatesExist() {
        // TEST TYPE: PRIMARY METHOD / EMPTY RESULT EDGE CASE
        // ARRANGE
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
        RedemptionExpiryScheduler scheduler =
                new RedemptionExpiryScheduler(redemptionRepository, lifecycleService, fixedClock);
        ReflectionTestUtils.setField(scheduler, "batchSize", 100);
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        when(redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 100))).thenReturn(List.of());

        // ACT
        scheduler.expireReservations();

        // ASSERT
        verify(redemptionRepository).findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 100));
        // VERIFY
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void expireReservationsAttemptsEveryCandidateAndContinuesAfterOneFailure() {
        // TEST TYPE: NEGATIVE / RESILIENCE TEST
        // ARRANGE
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
        RedemptionExpiryScheduler scheduler =
                new RedemptionExpiryScheduler(redemptionRepository, lifecycleService, fixedClock);
        ReflectionTestUtils.setField(scheduler, "batchSize", 100);
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        when(redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 100)))
                .thenReturn(List.of("RSV-1", "RSV-2", "RSV-3"));
        when(lifecycleService.expireIfDue("RSV-1")).thenReturn(true);
        when(lifecycleService.expireIfDue("RSV-2"))
                .thenThrow(new RuntimeException("temporary persistence failure"));
        when(lifecycleService.expireIfDue("RSV-3")).thenReturn(false);

        // ACT
        assertDoesNotThrow(scheduler::expireReservations);

        // ASSERT
        verify(lifecycleService).expireIfDue("RSV-1");
        verify(lifecycleService).expireIfDue("RSV-2");
        verify(lifecycleService).expireIfDue("RSV-3");
        // VERIFY
        verify(redemptionRepository).findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 100));
    }

    @Test
    void expireReservationsUsesConfiguredBatchSize() {
        // TEST TYPE: EDGE-CASE TEST - configurable scheduler batch size
        // ARRANGE
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
        RedemptionExpiryScheduler scheduler =
                new RedemptionExpiryScheduler(redemptionRepository, lifecycleService, fixedClock);
        ReflectionTestUtils.setField(scheduler, "batchSize", 25);
        LocalDateTime now = LocalDateTime.of(2027, 1, 1, 10, 0);
        when(redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 25))).thenReturn(List.of());

        // ACT
        scheduler.expireReservations();

        // ASSERT
        verify(redemptionRepository).findExpiredReservationCodes(
                RedemptionStatus.RESERVED, now, PageRequest.of(0, 25));
        // VERIFY
        verifyNoInteractions(lifecycleService);
    }
}