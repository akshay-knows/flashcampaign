package com.flashcampaign.catalog.offer.service;

import com.flashcampaign.catalog.common.exception.ResourceNotFoundException;
import com.flashcampaign.catalog.offer.dto.request.CreateOfferRequest;
import com.flashcampaign.catalog.offer.dto.request.OfferTermsRequest;
import com.flashcampaign.catalog.offer.dto.response.OfferResponse;
import com.flashcampaign.catalog.offer.dto.response.OfferVersionResponse;
import com.flashcampaign.catalog.offer.entity.Offer;
import com.flashcampaign.catalog.offer.entity.OfferVersion;
import com.flashcampaign.catalog.offer.enums.OfferStatus;
import com.flashcampaign.catalog.offer.enums.OfferType;
import com.flashcampaign.catalog.offer.mapper.OfferMapper;
import com.flashcampaign.catalog.offer.repository.OfferRepository;
import com.flashcampaign.catalog.offer.repository.OfferVersionRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferServiceImplTest {

    @Mock
    private OfferRepository offerRepository;

    @Mock
    private OfferVersionRepository offerVersionRepository;

    @Mock
    private OfferMapper mapper;

    @InjectMocks
    private OfferServiceImpl offerService;

    @Test
    void createOffer_rejectsPercentageAboveOneHundredBeforePersistence() {
        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("INVALID-PERCENT");
        request.setOfferName("Invalid percentage");
        OfferTermsRequest terms = new OfferTermsRequest();
        terms.setOfferType(OfferType.PERCENTAGE);
        terms.setDiscountValue(new BigDecimal("100.01"));
        terms.setCurrency("INR");
        terms.setMinimumCartValue(BigDecimal.ZERO);
        request.setInitialVersion(terms);

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> offerService.createOffer(request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Percentage discount cannot exceed 100.");
        verifyNoInteractions(offerRepository, offerVersionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // CREATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void createOffer_shouldCreateOfferAndInitialVersion_whenRequestIsValid() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("SUMMER-OFFER");
        request.setOfferName("Summer Discount");
        request.setDescription("Summer discount offer");

        OfferTermsRequest initialVersion = new OfferTermsRequest();
        initialVersion.setOfferType(OfferType.PERCENTAGE);
        initialVersion.setDiscountValue(new BigDecimal("20"));
        initialVersion.setCurrency("INR");
        initialVersion.setMinimumCartValue(new BigDecimal("500"));
        initialVersion.setMaximumDiscountAmount(new BigDecimal("200"));
        request.setInitialVersion(initialVersion);
        OfferTermsRequest terms = request.getInitialVersion();
        Offer mappedOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(mappedOffer, "id", 10L);
        Offer savedOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(savedOffer, "id", 10L);
        OfferVersion mappedVersion = OfferVersion.builder()
                .offer(savedOffer)
                .versionNumber(1L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersion savedVersion = OfferVersion.builder()
                .offer(savedOffer)
                .versionNumber(1L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .latestVersionNumber(1L)
                .build();

        when(offerRepository.existsByOfferCode("SUMMER-OFFER")).thenReturn(false);
        when(mapper.mapToEntity(request)).thenReturn(mappedOffer);
        when(offerRepository.save(mappedOffer)).thenReturn(savedOffer);
        when(mapper.mapToVersionEntity(terms, savedOffer, 1L)).thenReturn(mappedVersion);
        when(offerVersionRepository.save(mappedVersion)).thenReturn(savedVersion);
        when(mapper.mapToResponse(savedOffer, 1L)).thenReturn(expected);

        // ACT
        OfferResponse result = offerService.createOffer(request);

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(offerRepository).existsByOfferCode("SUMMER-OFFER");
        verify(mapper).mapToEntity(request);
        verify(offerRepository).save(mappedOffer);
        verify(mapper).mapToVersionEntity(terms, savedOffer, 1L);
        verify(offerVersionRepository).save(mappedVersion);
        verify(mapper).mapToResponse(savedOffer, 1L);
    }

    @Test
    void createOffer_shouldReject_whenOfferCodeAlreadyExists() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("SUMMER-OFFER");
        request.setOfferName("Summer Discount");
        request.setDescription("Summer discount offer");

        OfferTermsRequest initialVersion = new OfferTermsRequest();
        initialVersion.setOfferType(OfferType.PERCENTAGE);
        initialVersion.setDiscountValue(new BigDecimal("20"));
        initialVersion.setCurrency("INR");
        initialVersion.setMinimumCartValue(new BigDecimal("500"));
        initialVersion.setMaximumDiscountAmount(new BigDecimal("200"));
        request.setInitialVersion(initialVersion);
        when(offerRepository.existsByOfferCode("SUMMER-OFFER")).thenReturn(true);

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.createOffer(request));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalArgumentException.class);

        // VERIFY
        verify(offerRepository).existsByOfferCode("SUMMER-OFFER");
        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    // -------------------------------------------------------------------------
    // GET OFFER BY ID
    // -------------------------------------------------------------------------

    @Test
    void getOfferById_shouldReturnOfferWithLatestVersion_whenOfferExists() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latestVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(3L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .latestVersionNumber(3L)
                .build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latestVersion));
        when(mapper.mapToResponse(offer, 3L)).thenReturn(expected);

        // ACT
        OfferResponse result = offerService.getOfferById(10L);

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(mapper).mapToResponse(offer, 3L);
    }

    @Test
    void getOfferById_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferById(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferById_shouldThrowNotFound_whenOfferHasNoVersion() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferById(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET OFFER BY CODE
    // -------------------------------------------------------------------------

    @Test
    void getOfferByCode_shouldReturnOfferWithLatestVersion_whenOfferExists() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latestVersion = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .latestVersionNumber(2L)
                .build();

        when(offerRepository.findByOfferCode("SUMMER-OFFER")).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latestVersion));
        when(mapper.mapToResponse(offer, 2L)).thenReturn(expected);

        // ACT
        OfferResponse result = offerService.getOfferByCode("SUMMER-OFFER");

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(offerRepository).findByOfferCode("SUMMER-OFFER");
        verify(offerVersionRepository).findTopByOfferIdOrderByVersionNumberDesc(10L);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void getOfferByCode_shouldThrowNotFound_whenOfferCodeDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findByOfferCode("UNKNOWN")).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferByCode("UNKNOWN"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferByCode_shouldThrowNotFound_whenOfferHasNoVersion() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findByOfferCode("SUMMER-OFFER")).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferByCode("SUMMER-OFFER"));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET ALL OFFERS
    // -------------------------------------------------------------------------

    @Test
    void getAllOffers_shouldReturnOffersWithLatestVersions_whenOffersExist() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer firstOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(firstOffer, "id", 10L);
        Offer secondOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(secondOffer, "id", 20L);
        OfferVersion firstLatest = OfferVersion.builder()
                .offer(firstOffer)
                .versionNumber(3L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersion secondLatest = OfferVersion.builder()
                .offer(secondOffer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse firstResponse = OfferResponse.builder().offerCode("FIRST").build();
        OfferResponse secondResponse = OfferResponse.builder().offerCode("SECOND").build();

        when(offerRepository.findAll()).thenReturn(List.of(firstOffer, secondOffer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(firstLatest));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(20L))
                .thenReturn(Optional.of(secondLatest));
        when(mapper.mapToResponse(firstOffer, 3L)).thenReturn(firstResponse);
        when(mapper.mapToResponse(secondOffer, 2L)).thenReturn(secondResponse);

        // ACT
        List<OfferResponse> result = offerService.getAllOffers();

        // ASSERT
        assertThat(result).containsExactly(firstResponse, secondResponse);
        // VERIFY
        verify(mapper).mapToResponse(firstOffer, 3L);
        verify(mapper).mapToResponse(secondOffer, 2L);
    }

    @Test
    void getAllOffers_shouldReturnEmptyList_whenNoOffersExist() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        when(offerRepository.findAll()).thenReturn(List.of());

        // ACT
        List<OfferResponse> result = offerService.getAllOffers();

        // ASSERT
        assertThat(result).isEmpty();
        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getAllOffers_shouldThrowNotFound_whenAnOfferHasNoVersion() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findAll()).thenReturn(List.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getAllOffers());

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET OFFER VERSIONS
    // -------------------------------------------------------------------------

    @Test
    void getOfferVersions_shouldReturnMappedVersionHistory_whenOfferExists() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion first = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersion second = OfferVersion.builder()
                .offer(offer)
                .versionNumber(1L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersionResponse firstResponse = OfferVersionResponse.builder().versionNumber(2L).build();
        OfferVersionResponse secondResponse = OfferVersionResponse.builder().versionNumber(1L).build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(List.of(first, second));
        when(mapper.mapToVersionResponse(first)).thenReturn(firstResponse);
        when(mapper.mapToVersionResponse(second)).thenReturn(secondResponse);

        // ACT
        List<OfferVersionResponse> result = offerService.getOfferVersions(10L);

        // ASSERT
        assertThat(result).containsExactly(firstResponse, secondResponse);
    

        // VERIFY
        // No additional interaction verification is needed for this result-focused test.
    }

    @Test
    void getOfferVersions_shouldReturnEmptyList_whenOfferHasNoVersions() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(List.of());

        // ACT
        List<OfferVersionResponse> result = offerService.getOfferVersions(10L);

        // ASSERT
        assertThat(result).isEmpty();
        // VERIFY
        verifyNoInteractions(mapper);
    }

    @Test
    void getOfferVersions_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferVersions(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // GET A SPECIFIC OFFER VERSION
    // -------------------------------------------------------------------------

    @Test
    void getOfferVersion_shouldReturnVersion_whenOfferAndVersionExist() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion version = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersionResponse expected = OfferVersionResponse.builder().versionNumber(2L).build();

        when(offerRepository.existsById(10L)).thenReturn(true);
        when(offerVersionRepository.findByOfferIdAndVersionNumber(10L, 2L))
                .thenReturn(Optional.of(version));
        when(mapper.mapToVersionResponse(version)).thenReturn(expected);

        // ACT
        OfferVersionResponse result = offerService.getOfferVersion(10L, 2L);

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(mapper).mapToVersionResponse(version);
    }

    @Test
    void getOfferVersion_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.existsById(10L)).thenReturn(false);

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferVersion(10L, 2L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferVersion_shouldThrowNotFound_whenVersionDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.existsById(10L)).thenReturn(true);
        when(offerVersionRepository.findByOfferIdAndVersionNumber(10L, 2L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.getOfferVersion(10L, 2L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // CREATE OFFER VERSION
    // -------------------------------------------------------------------------

    @Test
    void createOfferVersion_rejectsPercentageAboveOneHundredBeforePersistence() {
        // ARRANGE: A percentage greater than 100 is invalid for every offer version.
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("100.01"));
        request.setCurrency("INR");
        request.setMinimumCartValue(BigDecimal.ZERO);

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.createOfferVersion(10L, request));

        // ASSERT
        assertThat(thrown)
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Percentage discount cannot exceed 100.");

        // VERIFY: Reject invalid terms before reading or writing persistence state.
        verifyNoInteractions(offerRepository, offerVersionRepository, mapper);
    }

    @Test
    void createOfferVersion_shouldCreateNextVersion_whenOfferAndLatestVersionExist() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latest = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("200"));
        OfferVersion mapped = OfferVersion.builder()
                .offer(offer)
                .versionNumber(3L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersion saved = OfferVersion.builder()
                .offer(offer)
                .versionNumber(3L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferVersionResponse expected = OfferVersionResponse.builder().versionNumber(3L).build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));
        when(mapper.mapToVersionEntity(request, offer, 3L)).thenReturn(mapped);
        when(offerVersionRepository.save(mapped)).thenReturn(saved);
        when(mapper.mapToVersionResponse(saved)).thenReturn(expected);

        // ACT
        OfferVersionResponse result = offerService.createOfferVersion(10L, request);

        // ASSERT
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(mapper).mapToVersionEntity(request, offer, 3L);
        verify(offerVersionRepository).save(mapped);
        verify(mapper).mapToVersionResponse(saved);
    }

    @Test
    void createOfferVersion_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("200"));

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.createOfferVersion(10L, request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
        verifyNoInteractions(offerVersionRepository);
    }

    @Test
    void createOfferVersion_shouldThrowNotFound_whenNoPreviousVersionExists() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("200"));

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.createOfferVersion(10L, request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(mapper);
        verify(offerVersionRepository, never()).save(any(OfferVersion.class));
    }

    @Test
    void createOfferVersion_shouldThrowArithmeticException_whenVersionNumberOverflows() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latest = OfferVersion.builder()
                .offer(offer)
                .versionNumber(Long.MAX_VALUE)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));

        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("200"));

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.createOfferVersion(10L, request));

        // ASSERT
        assertThat(thrown).isInstanceOf(ArithmeticException.class);

        // VERIFY
        verifyNoInteractions(mapper);
        verify(offerVersionRepository, never()).save(any(OfferVersion.class));
    }

    // -------------------------------------------------------------------------
    // ACTIVATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void activateOffer_shouldActivateOffer_whenOfferHasAtLeastOneVersion() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latest = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .status(OfferStatus.ACTIVE)
                .latestVersionNumber(2L)
                .build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));
        when(offerRepository.save(offer)).thenReturn(offer);
        when(mapper.mapToResponse(offer, 2L)).thenReturn(expected);

        // ACT
        OfferResponse result = offerService.activateOffer(10L);

        // ASSERT
        assertThat(offer.getStatus()).isEqualTo(OfferStatus.ACTIVE);
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(offerRepository).save(offer);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void activateOffer_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.activateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void activateOffer_shouldReject_whenOfferIsAlreadyActive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Offer activeOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(activeOffer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(activeOffer));

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.activateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    @Test
    void activateOffer_shouldReject_whenOfferHasNoVersion() {
        // TEST TYPE: EDGE-CASE TEST (empty result, missing state/data, or numeric boundary)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.activateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verify(offerRepository, never()).save(any(Offer.class));
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // DEACTIVATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void deactivateOffer_shouldDeactivateOffer_whenOfferIsActive() {
        // TEST TYPE: PRIMARY METHOD TEST (successful path)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        OfferVersion latest = OfferVersion.builder()
                .offer(offer)
                .versionNumber(2L)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .status(OfferStatus.INACTIVE)
                .latestVersionNumber(2L)
                .build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));
        when(offerRepository.save(offer)).thenReturn(offer);
        when(mapper.mapToResponse(offer, 2L)).thenReturn(expected);

        // ACT
        OfferResponse result = offerService.deactivateOffer(10L);

        // ASSERT
        assertThat(offer.getStatus()).isEqualTo(OfferStatus.INACTIVE);
        assertThat(result).isSameAs(expected);
        // VERIFY
        verify(offerRepository).save(offer);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void deactivateOffer_shouldThrowNotFound_whenOfferDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.deactivateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void deactivateOffer_shouldReject_whenOfferIsNotActive() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Offer draftOffer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.DRAFT)
                .build();
        ReflectionTestUtils.setField(draftOffer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(draftOffer));

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.deactivateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(IllegalStateException.class);

        // VERIFY
        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    @Test
    void deactivateOffer_shouldThrowNotFound_whenLatestVersionDoesNotExist() {
        // TEST TYPE: NEGATIVE / BUSINESS-RULE TEST (expected rejection or exception)
        // ARRANGE

        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(OfferStatus.ACTIVE)
                .build();
        ReflectionTestUtils.setField(offer, "id", 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        // ACT
        Throwable thrown = catchThrowable(() -> offerService.deactivateOffer(10L));

        // ASSERT
        assertThat(thrown).isInstanceOf(ResourceNotFoundException.class);

        // VERIFY
        verify(offerRepository, never()).save(any(Offer.class));
        verifyNoInteractions(mapper);
    }

}
