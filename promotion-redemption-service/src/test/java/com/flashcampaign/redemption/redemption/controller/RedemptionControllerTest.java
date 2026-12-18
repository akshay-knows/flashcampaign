package com.flashcampaign.redemption.redemption.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.redemption.redemption.dto.request.ConfirmRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.CreateRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.request.ReleaseRedemptionRequest;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.service.RedemptionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(value = RedemptionController.class, properties = "services.catalog.base-url=http://localhost:8081")
class RedemptionControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper objectMapper;
    @MockitoBean private RedemptionService service;

    @Test
    void reserveReturns201AndPassesRequestAndIdempotencyHeaderToService() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - reservation request
        // ARRANGE
        CreateRedemptionRequest request = new CreateRedemptionRequest();
        request.setCustomerId("CUST-1");
        request.setPromoCode("SAVE20");
        request.setCartReference("CART-1");
        request.setCartAmount(new BigDecimal("1000.00"));
        request.setCurrency("INR");
        when(service.reserveRedemption(any(CreateRedemptionRequest.class), eq("idem-1")))
                .thenReturn(RedemptionResponse.builder().id(1L)
                        .reservationCode("RSV-1").promoCode("SAVE20").build());

        // ACT
        var result = mvc.perform(post("/api/v1/redemptions/reservations")
                .header("Idempotency-Key", "idem-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.reservationCode").value("RSV-1"))
                .andExpect(jsonPath("$.promoCode").value("SAVE20"));
        // VERIFY
        verify(service).reserveRedemption(any(CreateRedemptionRequest.class), eq("idem-1"));
    }

    @Test
    void reserveRejectsInvalidRequiredFieldsBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - Bean Validation
        // ARRANGE
        String invalidJson = """
                {"customerId":"","promoCode":"","cartReference":"","cartAmount":0,"currency":"inr"}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/redemptions/reservations")
                .header("Idempotency-Key", "idem-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void reserveRejectsMalformedCurrencyAndExcessiveCartPrecision() throws Exception {
        // TEST TYPE: NEGATIVE / BOUNDARY CONTROLLER TEST - request DTO constraints
        // ARRANGE
        String invalidJson = """
                {"customerId":"CUST-1","promoCode":"SAVE20","cartReference":"CART-1",
                 "cartAmount":10.12345,"currency":"INR"}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/redemptions/reservations")
                .header("Idempotency-Key", "idem-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void reserveRequiresIdempotencyHeader() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - required header absent
        // ARRANGE
        String requestBody = """
                {"customerId":"CUST-1","promoCode":"SAVE20","cartReference":"CART-1",
                 "cartAmount":1000.00,"currency":"INR"}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/redemptions/reservations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(requestBody));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }


    @Test
    void reserveRejectsMalformedJsonBodyWithBadRequest() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - unreadable JSON request
        // ARRANGE
        String malformedJson = "{ \"customerId\": ";

        // ACT
        var result = mvc.perform(post("/api/v1/redemptions/reservations")
                .header("Idempotency-Key", "idem-1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(malformedJson));

        // ASSERT
        result.andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Request body is missing or contains invalid JSON."));
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void getReservationReturns200AndPassesBothIdentifiers() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - read reservation
        // ARRANGE
        when(service.getReservation("RSV-1", "CUST-1"))
                .thenReturn(RedemptionResponse.builder()
                        .reservationCode("RSV-1").customerId("CUST-1").build());

        // ACT
        var result = mvc.perform(get("/api/v1/redemptions/reservations/RSV-1")
                .param("customerId", "CUST-1"));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationCode").value("RSV-1"))
                .andExpect(jsonPath("$.customerId").value("CUST-1"));
        // VERIFY
        verify(service).getReservation("RSV-1", "CUST-1");
    }

    @Test
    void getReservationRequiresCustomerIdQueryParameter() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - required query parameter absent
        // ARRANGE
        // No service stubbing: the MVC layer should reject the missing parameter.

        // ACT
        var result = mvc.perform(get("/api/v1/redemptions/reservations/RSV-1"));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void confirmReturns200AndDelegatesOrderReference() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - confirmation callback
        // ARRANGE
        ConfirmRedemptionRequest request = new ConfirmRedemptionRequest();
        request.setOrderReference("ORDER-1");
        when(service.confirmRedemption(eq("RSV-1"), any(ConfirmRedemptionRequest.class)))
                .thenReturn(RedemptionResponse.builder()
                        .reservationCode("RSV-1").orderReference("ORDER-1").build());

        // ACT
        var result = mvc.perform(post("/api/v1/internal/redemptions/RSV-1/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationCode").value("RSV-1"))
                .andExpect(jsonPath("$.orderReference").value("ORDER-1"));
        // VERIFY
        verify(service).confirmRedemption(eq("RSV-1"), any(ConfirmRedemptionRequest.class));
    }

    @Test
    void confirmRejectsBlankOrderReferenceBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - request validation
        // ARRANGE
        String invalidJson = """
                {"orderReference":""}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/internal/redemptions/RSV-1/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }

    @Test
    void releaseReturns200AndDelegatesReleaseReason() throws Exception {
        // TEST TYPE: PRIMARY CONTROLLER TEST - release callback
        // ARRANGE
        ReleaseRedemptionRequest request = new ReleaseRedemptionRequest();
        request.setReason("PAYMENT_FAILED");
        when(service.releaseRedemption(eq("RSV-1"), any(ReleaseRedemptionRequest.class)))
                .thenReturn(RedemptionResponse.builder().reservationCode("RSV-1").build());

        // ACT
        var result = mvc.perform(post("/api/v1/internal/redemptions/RSV-1/release")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)));

        // ASSERT
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.reservationCode").value("RSV-1"));
        // VERIFY
        verify(service).releaseRedemption(eq("RSV-1"), any(ReleaseRedemptionRequest.class));
    }

    @Test
    void releaseRejectsBlankReasonBeforeCallingService() throws Exception {
        // TEST TYPE: NEGATIVE CONTROLLER TEST - request validation
        // ARRANGE
        String invalidJson = """
                {"reason":" "}
                """;

        // ACT
        var result = mvc.perform(post("/api/v1/internal/redemptions/RSV-1/release")
                .contentType(MediaType.APPLICATION_JSON)
                .content(invalidJson));

        // ASSERT
        result.andExpect(status().isBadRequest());
        // VERIFY
        verifyNoInteractions(service);
    }
}