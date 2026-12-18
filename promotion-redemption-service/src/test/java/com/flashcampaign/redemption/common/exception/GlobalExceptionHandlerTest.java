package com.flashcampaign.redemption.common.exception;

import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleNotFoundReturns404AndRequestPath() {
        // TEST TYPE: EXCEPTION HANDLER TEST - resource not found
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/campaigns/MISSING");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleNotFound(new ResourceNotFoundException("Campaign not found"), request);

        // ASSERT
        assertAll(
                () -> assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode()),
                () -> assertEquals(404, response.getBody().status()),
                () -> assertEquals("Not Found", response.getBody().error()),
                () -> assertEquals("Campaign not found", response.getBody().message()),
                () -> assertEquals("/api/v1/campaigns/MISSING", response.getBody().path()),
                () -> assertNotNull(response.getBody().timestamp())
        );
        // VERIFY
        // This handler is a direct unit; its ResponseEntity is the observable contract.
    }

    @Test
    void handleAlreadyExistsReturns409() {
        // TEST TYPE: EXCEPTION HANDLER TEST - duplicate resource
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/policies");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleAlreadyExists(new ResourceAlreadyExistsException("Policy exists"), request);

        // ASSERT
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Policy exists", response.getBody().message());
        // VERIFY
        // The returned response proves duplicate resources are exposed as HTTP 409.
    }

    @Test
    void handleConflictReturns409ForIdempotencyAndLifecycleConflicts() {
        // TEST TYPE: EXCEPTION HANDLER TEST - conflict status
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/redemptions");

        // ACT
        ResponseEntity<ApiErrorResponse> response = handler.handleConflict(
                new IdempotencyConflictException("Idempotency key conflict"), request);

        // ASSERT
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("Idempotency key conflict", response.getBody().message());
        // VERIFY
        // The same handler method is registered for redemption, reservation-expiry and idempotency conflicts.
    }

    @Test
    void handleIneligibleReturns422() {
        // TEST TYPE: EXCEPTION HANDLER TEST - business eligibility rejection
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/redemptions");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleIneligible(new PromotionEligibilityException("Minimum cart value not reached"), request);

        // ASSERT
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, response.getStatusCode());
        assertEquals(422, response.getBody().status());
        assertEquals("Minimum cart value not reached", response.getBody().message());
        // VERIFY
        // A valid request rejected by a promotion rule maps to HTTP 422.
    }

    @Test
    void handleCatalogUnavailableReturns503() {
        // TEST TYPE: EXCEPTION HANDLER TEST - upstream Catalog service outage
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/redemptions");

        // ACT
        ResponseEntity<ApiErrorResponse> response = handler.handleCatalogUnavailable(
                new CatalogServiceUnavailableException("Catalog temporarily unavailable",
                        new RuntimeException("connection refused")), request);

        // ASSERT
        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
        assertEquals("Catalog temporarily unavailable", response.getBody().message());
        // VERIFY
        // Upstream availability problems are separated from caller validation failures.
    }

    @Test
    void handleConstraintViolationReturns400() {
        // TEST TYPE: EXCEPTION HANDLER TEST - method/path/query constraint violation
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/offers/0");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleConstraintViolation(new ConstraintViolationException("offerId must be positive", Set.of()), request);

        // ASSERT
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("offerId must be positive", response.getBody().message());
        // VERIFY
        // The invalid path/query constraint is represented as a client error.
    }

    @Test
    void handleMissingRequestParameterReturns400AndNamesParameter() {
        // TEST TYPE: NEGATIVE TEST - required query parameter missing
        // ARRANGE
        MockHttpServletRequest request =
                new MockHttpServletRequest("GET", "/api/v1/redemptions/reservations/RSV-1");
        MissingServletRequestParameterException exception =
                new MissingServletRequestParameterException("customerId", "String");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleMissingRequestParameter(exception, request);

        // ASSERT
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertTrue(response.getBody().message().contains("customerId"));
        // VERIFY
        // Missing required query parameters must not reach the generic 500 handler.
    }

    @Test
    void handleDataIntegrityReturns409WithoutLeakingDatabaseDetails() {
        // TEST TYPE: EXCEPTION HANDLER TEST - persistence uniqueness or integrity conflict
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/redemptions");

        // ACT
        ResponseEntity<ApiErrorResponse> response = handler.handleDataIntegrity(
                new DataIntegrityViolationException("duplicate key uk_redemption"), request);

        // ASSERT
        assertEquals(HttpStatus.CONFLICT, response.getStatusCode());
        assertEquals("The request conflicts with existing data or a database constraint.",
                response.getBody().message());
        // VERIFY
        assertFalse(response.getBody().message().contains("uk_redemption"));
    }

    @Test
    void handleBadRequestReturns400() {
        // TEST TYPE: EXCEPTION HANDLER TEST - illegal argument
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/redemptions");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleBadRequest(new IllegalArgumentException("Reservation code is required"), request);

        // ASSERT
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Reservation code is required", response.getBody().message());
        // VERIFY
        // Invalid caller input maps to HTTP 400.
    }

    @Test
    void handleUnexpectedReturnsGeneric500Message() {
        // TEST TYPE: EXCEPTION HANDLER TEST - unexpected server failure
        // ARRANGE
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/redemptions");
        request.setMethod("GET");

        // ACT
        ResponseEntity<ApiErrorResponse> response =
                handler.handleUnexpected(new RuntimeException("private database details"), request);

        // ASSERT
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected server error occurred.", response.getBody().message());
        // VERIFY
        assertFalse(response.getBody().message().contains("private database details"));
    }
}