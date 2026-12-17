package com.flashcampaign.catalog.offer.controller;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.flashcampaign.catalog.offer.dto.request.*;
import com.flashcampaign.catalog.offer.dto.response.*;
import com.flashcampaign.catalog.offer.enums.*;
import com.flashcampaign.catalog.offer.service.OfferService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import java.math.BigDecimal;
import java.util.List;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
@WebMvcTest(OfferController.class)
class OfferControllerTest {
 @Autowired MockMvc mvc; @Autowired ObjectMapper mapper; @MockitoBean OfferService service;
 @Test void createOfferReturns201() throws Exception {
  CreateOfferRequest req=new CreateOfferRequest(); req.setOfferCode("OFF20"); req.setOfferName("Twenty percent");
  OfferTermsRequest terms=new OfferTermsRequest(); terms.setOfferType(OfferType.PERCENTAGE); terms.setDiscountValue(new BigDecimal("20")); terms.setCurrency("INR"); terms.setMinimumCartValue(new BigDecimal("500")); terms.setMaximumDiscountAmount(new BigDecimal("200")); req.setInitialVersion(terms);
  when(service.createOffer(any())).thenReturn(OfferResponse.builder().id(1L).offerCode("OFF20").offerName("Twenty percent").build());
  mvc.perform(post("/api/v1/admin/offers").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isCreated()).andExpect(jsonPath("$.offerCode").value("OFF20"));
  verify(service).createOffer(any(CreateOfferRequest.class));
 }
 @Test void createOfferRejectsInvalidNestedTerms() throws Exception {
  mvc.perform(post("/api/v1/admin/offers").contentType(MediaType.APPLICATION_JSON).content("{\"offerCode\":\"X\",\"offerName\":\"X\",\"initialVersion\":{\"currency\":\"inr\",\"discountValue\":0}}")).andExpect(status().isBadRequest());
  verifyNoInteractions(service);
 }
 @Test void getAllOffersReturnsList() throws Exception {
  when(service.getAllOffers()).thenReturn(List.of(OfferResponse.builder().id(1L).offerCode("OFF20").build()));
  mvc.perform(get("/api/v1/admin/offers")).andExpect(status().isOk()).andExpect(jsonPath("$[0].offerCode").value("OFF20")); verify(service).getAllOffers();
 }
 @Test void getOfferByIdReturnsOffer() throws Exception {
  when(service.getOfferById(1L)).thenReturn(OfferResponse.builder().id(1L).offerCode("OFF20").build());
  mvc.perform(get("/api/v1/admin/offers/1")).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(1)); verify(service).getOfferById(1L);
 }
 @Test void getOfferByCodeReturnsOffer() throws Exception {
  when(service.getOfferByCode("OFF20")).thenReturn(OfferResponse.builder().offerCode("OFF20").build());
  mvc.perform(get("/api/v1/admin/offers/code/OFF20")).andExpect(status().isOk()).andExpect(jsonPath("$.offerCode").value("OFF20")); verify(service).getOfferByCode("OFF20");
 }
 @Test void getOfferVersionsReturnsList() throws Exception {
  when(service.getOfferVersions(1L)).thenReturn(List.of(OfferVersionResponse.builder().offerId(1L).versionNumber(1L).build()));
  mvc.perform(get("/api/v1/admin/offers/1/versions")).andExpect(status().isOk()).andExpect(jsonPath("$[0].versionNumber").value(1)); verify(service).getOfferVersions(1L);
 }
 @Test void getOfferVersionReturnsVersion() throws Exception {
  when(service.getOfferVersion(1L,1L)).thenReturn(OfferVersionResponse.builder().offerId(1L).versionNumber(1L).build());
  mvc.perform(get("/api/v1/admin/offers/1/versions/1")).andExpect(status().isOk()).andExpect(jsonPath("$.versionNumber").value(1)); verify(service).getOfferVersion(1L,1L);
 }
 @Test void createOfferVersionReturns201() throws Exception {
  OfferTermsRequest req=new OfferTermsRequest(); req.setOfferType(OfferType.PERCENTAGE); req.setDiscountValue(new BigDecimal("10")); req.setCurrency("INR"); req.setMinimumCartValue(new BigDecimal("0"));
  when(service.createOfferVersion(eq(1L),any())).thenReturn(OfferVersionResponse.builder().offerId(1L).versionNumber(2L).build());
  mvc.perform(post("/api/v1/admin/offers/1/versions").contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(req))).andExpect(status().isCreated()).andExpect(jsonPath("$.versionNumber").value(2)); verify(service).createOfferVersion(eq(1L),any(OfferTermsRequest.class));
 }
 @Test void activateOfferReturns200() throws Exception {
  when(service.activateOffer(1L)).thenReturn(OfferResponse.builder().id(1L).status(OfferStatus.ACTIVE).build());
  mvc.perform(post("/api/v1/admin/offers/1/activate")).andExpect(status().isOk()); verify(service).activateOffer(1L);
 }
 @Test void deactivateOfferReturns200() throws Exception {
  when(service.deactivateOffer(1L)).thenReturn(OfferResponse.builder().id(1L).status(OfferStatus.INACTIVE).build());
  mvc.perform(post("/api/v1/admin/offers/1/deactivate")).andExpect(status().isOk()); verify(service).deactivateOffer(1L);
 }
}