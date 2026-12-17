package com.flashcampaign.redemption.scheduler;

import com.flashcampaign.redemption.redemption.enums.RedemptionStatus;
import com.flashcampaign.redemption.redemption.repository.RedemptionRepository;
import com.flashcampaign.redemption.redemption.service.RedemptionLifecycleTransactionService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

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

    @InjectMocks
    private RedemptionExpiryScheduler scheduler;

    @Test
    void expirySchedulerDoesNotCallLifecycleWhenNoCandidatesFound() {
        // Arrange
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
        scheduler = new RedemptionExpiryScheduler(redemptionRepository, lifecycleService, fixedClock);
        when(redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, LocalDateTime.of(2027, 1, 1, 10, 0), PageRequest.of(0, 100)))
                .thenReturn(List.of());

        // Act
        scheduler.expireReservations();

        // Assert / Verify
        verify(redemptionRepository).findExpiredReservationCodes(
                RedemptionStatus.RESERVED, LocalDateTime.of(2027, 1, 1, 10, 0), PageRequest.of(0, 100));
        verifyNoInteractions(lifecycleService);
    }

    @Test
    void expirySchedulerProcessesEveryCandidateEvenWhenOneFails() {
        // Arrange
        Clock fixedClock = Clock.fixed(Instant.parse("2027-01-01T10:00:00Z"), ZoneOffset.UTC);
        scheduler = new RedemptionExpiryScheduler(redemptionRepository, lifecycleService, fixedClock);
        when(redemptionRepository.findExpiredReservationCodes(
                RedemptionStatus.RESERVED, LocalDateTime.of(2027, 1, 1, 10, 0), PageRequest.of(0, 100)))
                .thenReturn(List.of("RSV-1", "RSV-2", "RSV-3"));
        when(lifecycleService.expireIfDue("RSV-1")).thenReturn(true);
        when(lifecycleService.expireIfDue("RSV-2")).thenThrow(new RuntimeException("temporary persistence failure"));
        when(lifecycleService.expireIfDue("RSV-3")).thenReturn(false);

        // Act
        assertDoesNotThrow(() -> scheduler.expireReservations());

        // Assert / Verify
        verify(lifecycleService).expireIfDue("RSV-1");
        verify(lifecycleService).expireIfDue("RSV-2");
        verify(lifecycleService).expireIfDue("RSV-3");
    }
}