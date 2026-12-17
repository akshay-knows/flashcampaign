package com.flashcampaign.redemption.redemption.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.redemption.redemption.dto.request.*;
import com.flashcampaign.redemption.redemption.dto.response.RedemptionResponse;
import com.flashcampaign.redemption.redemption.service.RedemptionService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(RedemptionController.class)
class RedemptionControllerTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @MockitoBean RedemptionService service;
 @Test void reserveReturns201AndPassesIdempotencyKey() throws Exception {
  CreateRedemptionRequest req=new CreateRedemptionRequest(); req.setCustomerId("CUST1"); req.setPromoCode("SAVE20"); req.setCartReference("CART1"); req.setCartAmount(new BigDecimal("1000")); req.setCurrency("INR");
  when(service.reserveRedemption(any(),"idem-1")).thenReturn(RedemptionResponse.builder().id(1L).reservationCode("RSV1").promoCode("SAVE20").build());
  mvc.perform(post("/api/v1/redemptions/reservations").header("Idempotency-Key","idem-1").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isCreated()).andExpect(jsonPath("$.reservationCode").value("RSV1"));
  verify(service).reserveRedemption(any(CreateRedemptionRequest.class),eq("idem-1"));
 }
 @Test void reserveRejectsInvalidBodyBeforeService() throws Exception {
  mvc.perform(post("/api/v1/redemptions/reservations").header("Idempotency-Key","idem-1").contentType(MediaType.APPLICATION_JSON).content("{\"customerId\":\"\",\"promoCode\":\"\",\"cartAmount\":0,\"currency\":\"inr\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
 @Test void reserveRequiresIdempotencyHeader() throws Exception {
  mvc.perform(post("/api/v1/redemptions/reservations").contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
 @Test void getReservationReturns200() throws Exception {
  when(service.getReservation("RSV1","CUST1")).thenReturn(RedemptionResponse.builder().reservationCode("RSV1").customerId("CUST1").build());
  mvc.perform(get("/api/v1/redemptions/reservations/RSV1").param("customerId","CUST1")).andExpect(status().isOk()).andExpect(jsonPath("$.reservationCode").value("RSV1")); verify(service).getReservation("RSV1","CUST1");
 }
 @Test void confirmReturns200() throws Exception {
  ConfirmRedemptionRequest req=new ConfirmRedemptionRequest(); req.setOrderReference("ORDER1");
  when(service.confirmRedemption(eq("RSV1"),any())).thenReturn(RedemptionResponse.builder().reservationCode("RSV1").orderReference("ORDER1").build());
  mvc.perform(post("/api/v1/internal/redemptions/RSV1/confirm").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isOk()).andExpect(jsonPath("$.orderReference").value("ORDER1")); verify(service).confirmRedemption(eq("RSV1"),any(ConfirmRedemptionRequest.class));
 }
 @Test void confirmRejectsInvalidBody() throws Exception {
  mvc.perform(post("/api/v1/internal/redemptions/RSV1/confirm").contentType(MediaType.APPLICATION_JSON).content("{\"orderReference\":\"\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
 @Test void releaseReturns200() throws Exception {
  ReleaseRedemptionRequest req=new ReleaseRedemptionRequest(); req.setReason("PAYMENT_FAILED");
  when(service.releaseRedemption(eq("RSV1"),any())).thenReturn(RedemptionResponse.builder().reservationCode("RSV1").build());
  mvc.perform(post("/api/v1/internal/redemptions/RSV1/release").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isOk()); verify(service).releaseRedemption(eq("RSV1"),any(ReleaseRedemptionRequest.class));
 }
 @Test void releaseRejectsInvalidBody() throws Exception {
  mvc.perform(post("/api/v1/internal/redemptions/RSV1/release").contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"\"}")).andExpect(status().isBadRequest()); verifyNoInteractions(service);
 }
}