package com.flashcampaign.catalog.common.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler exceptionHandler = new GlobalExceptionHandler();

    @Test
    void handleBusinessConflict_returnsConflictStatusAndClientMessage() {
        // ARRANGE
        String message = "Only DRAFT campaigns can be updated.";
        IllegalStateException exception = new IllegalStateException(message);

        // ACT
        ResponseEntity<Map<String, String>> response =
                exceptionHandler.handleBusinessConflict(exception);

        // ASSERT
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(response.getBody())
                .containsEntry("error", "Conflict")
                .containsEntry("message", message);
    }
}
