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
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

    // -------------------------------------------------------------------------
    // CREATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void createOffer_shouldCreateOfferAndInitialVersion_whenRequestIsValid() {
        CreateOfferRequest request = validCreateOfferRequest();
        OfferTermsRequest terms = request.getInitialVersion();
        Offer mappedOffer = offer(OfferStatus.DRAFT, 10L);
        Offer savedOffer = offer(OfferStatus.DRAFT, 10L);
        OfferVersion mappedVersion = offerVersion(savedOffer, 1L);
        OfferVersion savedVersion = offerVersion(savedOffer, 1L);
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

        OfferResponse result = offerService.createOffer(request);

        assertThat(result).isSameAs(expected);
        verify(offerRepository).existsByOfferCode("SUMMER-OFFER");
        verify(mapper).mapToEntity(request);
        verify(offerRepository).save(mappedOffer);
        verify(mapper).mapToVersionEntity(terms, savedOffer, 1L);
        verify(offerVersionRepository).save(mappedVersion);
        verify(mapper).mapToResponse(savedOffer, 1L);
    }

    @Test
    void createOffer_shouldReject_whenOfferCodeAlreadyExists() {
        CreateOfferRequest request = validCreateOfferRequest();
        when(offerRepository.existsByOfferCode("SUMMER-OFFER")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> offerService.createOffer(request));

        verify(offerRepository).existsByOfferCode("SUMMER-OFFER");
        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    // -------------------------------------------------------------------------
    // GET OFFER BY ID
    // -------------------------------------------------------------------------

    @Test
    void getOfferById_shouldReturnOfferWithLatestVersion_whenOfferExists() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion latestVersion = offerVersion(offer, 3L);
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .latestVersionNumber(3L)
                .build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latestVersion));
        when(mapper.mapToResponse(offer, 3L)).thenReturn(expected);

        OfferResponse result = offerService.getOfferById(10L);

        assertThat(result).isSameAs(expected);
        verify(mapper).mapToResponse(offer, 3L);
    }

    @Test
    void getOfferById_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferById(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferById_shouldThrowNotFound_whenOfferHasNoVersion() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferById(10L));

        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET OFFER BY CODE
    // -------------------------------------------------------------------------

    @Test
    void getOfferByCode_shouldReturnOfferWithLatestVersion_whenOfferExists() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion latestVersion = offerVersion(offer, 2L);
        OfferResponse expected = OfferResponse.builder()
                .offerCode("SUMMER-OFFER")
                .latestVersionNumber(2L)
                .build();

        when(offerRepository.findByOfferCode("SUMMER-OFFER")).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latestVersion));
        when(mapper.mapToResponse(offer, 2L)).thenReturn(expected);

        OfferResponse result = offerService.getOfferByCode("SUMMER-OFFER");

        assertThat(result).isSameAs(expected);
        verify(offerRepository).findByOfferCode("SUMMER-OFFER");
        verify(offerVersionRepository).findTopByOfferIdOrderByVersionNumberDesc(10L);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void getOfferByCode_shouldThrowNotFound_whenOfferCodeDoesNotExist() {
        when(offerRepository.findByOfferCode("UNKNOWN")).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferByCode("UNKNOWN"));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferByCode_shouldThrowNotFound_whenOfferHasNoVersion() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findByOfferCode("SUMMER-OFFER")).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferByCode("SUMMER-OFFER"));

        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET ALL OFFERS
    // -------------------------------------------------------------------------

    @Test
    void getAllOffers_shouldReturnOffersWithLatestVersions_whenOffersExist() {
        Offer firstOffer = offer(OfferStatus.ACTIVE, 10L);
        Offer secondOffer = offer(OfferStatus.DRAFT, 20L);
        OfferVersion firstLatest = offerVersion(firstOffer, 3L);
        OfferVersion secondLatest = offerVersion(secondOffer, 2L);
        OfferResponse firstResponse = OfferResponse.builder().offerCode("FIRST").build();
        OfferResponse secondResponse = OfferResponse.builder().offerCode("SECOND").build();

        when(offerRepository.findAll()).thenReturn(List.of(firstOffer, secondOffer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(firstLatest));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(20L))
                .thenReturn(Optional.of(secondLatest));
        when(mapper.mapToResponse(firstOffer, 3L)).thenReturn(firstResponse);
        when(mapper.mapToResponse(secondOffer, 2L)).thenReturn(secondResponse);

        List<OfferResponse> result = offerService.getAllOffers();

        assertThat(result).containsExactly(firstResponse, secondResponse);
        verify(mapper).mapToResponse(firstOffer, 3L);
        verify(mapper).mapToResponse(secondOffer, 2L);
    }

    @Test
    void getAllOffers_shouldReturnEmptyList_whenNoOffersExist() {
        when(offerRepository.findAll()).thenReturn(List.of());

        List<OfferResponse> result = offerService.getAllOffers();

        assertThat(result).isEmpty();
        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getAllOffers_shouldThrowNotFound_whenAnOfferHasNoVersion() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findAll()).thenReturn(List.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, offerService::getAllOffers);

        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // GET OFFER VERSIONS
    // -------------------------------------------------------------------------

    @Test
    void getOfferVersions_shouldReturnMappedVersionHistory_whenOfferExists() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion first = offerVersion(offer, 2L);
        OfferVersion second = offerVersion(offer, 1L);
        OfferVersionResponse firstResponse = OfferVersionResponse.builder().versionNumber(2L).build();
        OfferVersionResponse secondResponse = OfferVersionResponse.builder().versionNumber(1L).build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(List.of(first, second));
        when(mapper.mapToVersionResponse(first)).thenReturn(firstResponse);
        when(mapper.mapToVersionResponse(second)).thenReturn(secondResponse);

        List<OfferVersionResponse> result = offerService.getOfferVersions(10L);

        assertThat(result).containsExactly(firstResponse, secondResponse);
    }

    @Test
    void getOfferVersions_shouldReturnEmptyList_whenOfferHasNoVersions() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findAllByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(List.of());

        List<OfferVersionResponse> result = offerService.getOfferVersions(10L);

        assertThat(result).isEmpty();
        verifyNoInteractions(mapper);
    }

    @Test
    void getOfferVersions_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferVersions(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    // -------------------------------------------------------------------------
    // GET A SPECIFIC OFFER VERSION
    // -------------------------------------------------------------------------

    @Test
    void getOfferVersion_shouldReturnVersion_whenOfferAndVersionExist() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion version = offerVersion(offer, 2L);
        OfferVersionResponse expected = OfferVersionResponse.builder().versionNumber(2L).build();

        when(offerRepository.existsById(10L)).thenReturn(true);
        when(offerVersionRepository.findByOfferIdAndVersionNumber(10L, 2L))
                .thenReturn(Optional.of(version));
        when(mapper.mapToVersionResponse(version)).thenReturn(expected);

        OfferVersionResponse result = offerService.getOfferVersion(10L, 2L);

        assertThat(result).isSameAs(expected);
        verify(mapper).mapToVersionResponse(version);
    }

    @Test
    void getOfferVersion_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.existsById(10L)).thenReturn(false);

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferVersion(10L, 2L));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void getOfferVersion_shouldThrowNotFound_whenVersionDoesNotExist() {
        when(offerRepository.existsById(10L)).thenReturn(true);
        when(offerVersionRepository.findByOfferIdAndVersionNumber(10L, 2L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.getOfferVersion(10L, 2L));

        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // CREATE OFFER VERSION
    // -------------------------------------------------------------------------

    @Test
    void createOfferVersion_shouldCreateNextVersion_whenOfferAndLatestVersionExist() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion latest = offerVersion(offer, 2L);
        OfferTermsRequest request = validOfferTermsRequest();
        OfferVersion mapped = offerVersion(offer, 3L);
        OfferVersion saved = offerVersion(offer, 3L);
        OfferVersionResponse expected = OfferVersionResponse.builder().versionNumber(3L).build();

        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));
        when(mapper.mapToVersionEntity(request, offer, 3L)).thenReturn(mapped);
        when(offerVersionRepository.save(mapped)).thenReturn(saved);
        when(mapper.mapToVersionResponse(saved)).thenReturn(expected);

        OfferVersionResponse result = offerService.createOfferVersion(10L, request);

        assertThat(result).isSameAs(expected);
        verify(mapper).mapToVersionEntity(request, offer, 3L);
        verify(offerVersionRepository).save(mapped);
        verify(mapper).mapToVersionResponse(saved);
    }

    @Test
    void createOfferVersion_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.createOfferVersion(10L, validOfferTermsRequest()));

        verifyNoInteractions(mapper);
        verifyNoInteractions(offerVersionRepository);
    }

    @Test
    void createOfferVersion_shouldThrowNotFound_whenNoPreviousVersionExists() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.createOfferVersion(10L, validOfferTermsRequest()));

        verifyNoInteractions(mapper);
        verify(offerVersionRepository, never()).save(any(OfferVersion.class));
    }

    @Test
    void createOfferVersion_shouldThrowArithmeticException_whenVersionNumberOverflows() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion latest = offerVersion(offer, Long.MAX_VALUE);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.of(latest));

        assertThrows(ArithmeticException.class,
                () -> offerService.createOfferVersion(10L, validOfferTermsRequest()));

        verifyNoInteractions(mapper);
        verify(offerVersionRepository, never()).save(any(OfferVersion.class));
    }

    // -------------------------------------------------------------------------
    // ACTIVATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void activateOffer_shouldActivateOffer_whenOfferHasAtLeastOneVersion() {
        Offer offer = offer(OfferStatus.DRAFT, 10L);
        OfferVersion latest = offerVersion(offer, 2L);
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

        OfferResponse result = offerService.activateOffer(10L);

        assertThat(offer.getStatus()).isEqualTo(OfferStatus.ACTIVE);
        assertThat(result).isSameAs(expected);
        verify(offerRepository).save(offer);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void activateOffer_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.activateOffer(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void activateOffer_shouldReject_whenOfferIsAlreadyActive() {
        when(offerRepository.findById(10L))
                .thenReturn(Optional.of(offer(OfferStatus.ACTIVE, 10L)));

        assertThrows(IllegalStateException.class,
                () -> offerService.activateOffer(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    @Test
    void activateOffer_shouldReject_whenOfferHasNoVersion() {
        Offer offer = offer(OfferStatus.DRAFT, 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(IllegalStateException.class,
                () -> offerService.activateOffer(10L));

        verify(offerRepository, never()).save(any(Offer.class));
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // DEACTIVATE OFFER
    // -------------------------------------------------------------------------

    @Test
    void deactivateOffer_shouldDeactivateOffer_whenOfferIsActive() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        OfferVersion latest = offerVersion(offer, 2L);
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

        OfferResponse result = offerService.deactivateOffer(10L);

        assertThat(offer.getStatus()).isEqualTo(OfferStatus.INACTIVE);
        assertThat(result).isSameAs(expected);
        verify(offerRepository).save(offer);
        verify(mapper).mapToResponse(offer, 2L);
    }

    @Test
    void deactivateOffer_shouldThrowNotFound_whenOfferDoesNotExist() {
        when(offerRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.deactivateOffer(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
    }

    @Test
    void deactivateOffer_shouldReject_whenOfferIsNotActive() {
        when(offerRepository.findById(10L))
                .thenReturn(Optional.of(offer(OfferStatus.DRAFT, 10L)));

        assertThrows(IllegalStateException.class,
                () -> offerService.deactivateOffer(10L));

        verifyNoInteractions(offerVersionRepository, mapper);
        verify(offerRepository, never()).save(any(Offer.class));
    }

    @Test
    void deactivateOffer_shouldThrowNotFound_whenLatestVersionDoesNotExist() {
        Offer offer = offer(OfferStatus.ACTIVE, 10L);
        when(offerRepository.findById(10L)).thenReturn(Optional.of(offer));
        when(offerVersionRepository.findTopByOfferIdOrderByVersionNumberDesc(10L))
                .thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> offerService.deactivateOffer(10L));

        verify(offerRepository, never()).save(any(Offer.class));
        verifyNoInteractions(mapper);
    }

    // -------------------------------------------------------------------------
    // TEST DATA HELPERS
    // -------------------------------------------------------------------------

    private static CreateOfferRequest validCreateOfferRequest() {
        CreateOfferRequest request = new CreateOfferRequest();
        request.setOfferCode("SUMMER-OFFER");
        request.setOfferName("Summer Discount");
        request.setDescription("Summer discount offer");
        request.setInitialVersion(validOfferTermsRequest());
        return request;
    }

    private static OfferTermsRequest validOfferTermsRequest() {
        OfferTermsRequest request = new OfferTermsRequest();
        request.setOfferType(OfferType.PERCENTAGE);
        request.setDiscountValue(new BigDecimal("20"));
        request.setCurrency("INR");
        request.setMinimumCartValue(new BigDecimal("500"));
        request.setMaximumDiscountAmount(new BigDecimal("200"));
        return request;
    }

    private static Offer offer(OfferStatus status, Long id) {
        Offer offer = Offer.builder()
                .offerCode("SUMMER-OFFER")
                .offerName("Summer Discount")
                .description("Offer test data")
                .status(status)
                .build();
        ReflectionTestUtils.setField(offer, "id", id);
        return offer;
    }

    private static OfferVersion offerVersion(Offer offer, Long versionNumber) {
        return OfferVersion.builder()
                .offer(offer)
                .versionNumber(versionNumber)
                .offerType(OfferType.PERCENTAGE)
                .discountValue(new BigDecimal("20"))
                .currency("INR")
                .minimumCartValue(new BigDecimal("500"))
                .maximumDiscountAmount(new BigDecimal("200"))
                .build();
    }
}
