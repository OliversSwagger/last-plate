package za.co.y2ih.lastplate.modules.discovery.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryCriteria;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryRow;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoverySearchResult;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.DiscoveryProperties;
import za.co.y2ih.lastplate.modules.discovery.infrastructure.persistence.DiscoverySearchRepository;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Spec 04 tests A-01..A-08 and the result mapping rules of DiscoveryService. No database needed. */
@ExtendWith(MockitoExtension.class)
class DiscoveryServiceTest {

    @Mock private DiscoverySearchRepository repository;

    private final DiscoveryProperties properties = new DiscoveryProperties(25, 100, 50);

    private DiscoveryService service;
    private Organisation approvedConsumer;

    @BeforeEach
    void setUp() {
        service = new DiscoveryService(repository, properties);
        approvedConsumer = organisation(PlatformRole.SERVICE_CONSUMER, OrganisationStatus.APPROVED);
    }

    // ── A-01..A-03: authorisation ────────────────────────────────────────

    @Test
    void shouldAllowAnApprovedServiceConsumer() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        DiscoveryPage page = service.search(approvedConsumer, query(null, null, null, 0, null));

        assertThat(page.content()).isEmpty();
        verify(repository).search(any());
    }

    @Test
    void shouldRefuseAServiceProvider() {
        Organisation provider = organisation(PlatformRole.SERVICE_PROVIDER, OrganisationStatus.APPROVED);

        assertThatThrownBy(() -> service.search(provider, query(null, null, null, 0, null)))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRefuseAConsumerWhoIsNotApproved() {
        for (OrganisationStatus status : List.of(OrganisationStatus.PENDING_VERIFICATION,
                OrganisationStatus.PENDING_REVIEW, OrganisationStatus.MORE_INFO_REQUIRED,
                OrganisationStatus.REJECTED, OrganisationStatus.SUSPENDED)) {
            Organisation consumer = organisation(PlatformRole.SERVICE_CONSUMER, status);
            assertThatThrownBy(() -> service.search(consumer, query(null, null, null, 0, null)))
                    .as("status %s", status)
                    .isInstanceOf(AccessDeniedException.class);
        }
        verifyNoInteractions(repository);
    }

    // ── A-04, A-05: origin validation ────────────────────────────────────

    @Test
    void shouldRejectLatitudeWithoutLongitudeAndTheReverse() {
        assertThatThrownBy(() -> service.search(approvedConsumer, query(-33.9, null, null, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(approvedConsumer, query(null, 18.4, null, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectCoordinatesOutOfRangeOrOutsideSouthAfrica() {
        assertThatThrownBy(() -> service.search(approvedConsumer, query(95.0, 18.4, null, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(approvedConsumer, query(-33.9, 200.0, null, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
        // London
        assertThatThrownBy(() -> service.search(approvedConsumer, query(51.5, -0.12, null, 0, null)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("South Africa");
        verifyNoInteractions(repository);
    }

    // ── A-06: radius ─────────────────────────────────────────────────────

    @Test
    void shouldUseTheConfiguredDefaultRadiusWhenNoneIsGiven() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        service.search(approvedConsumer, query(-33.9, 18.4, null, 0, null));

        assertThat(captureCriteria().radiusMetres()).isEqualTo(25_000.0);
    }

    @Test
    void shouldConvertAnExplicitRadiusToMetres() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        service.search(approvedConsumer, query(-33.9, 18.4, 100, 0, null));

        assertThat(captureCriteria().radiusMetres()).isEqualTo(100_000.0);
    }

    @Test
    void shouldRejectARadiusBelowOneOrAboveTheMaximum() {
        for (int radius : new int[]{0, -5, 101, 1000}) {
            assertThatThrownBy(() -> service.search(approvedConsumer, query(-33.9, 18.4, radius, 0, null)))
                    .as("radius %d", radius)
                    .isInstanceOf(IllegalArgumentException.class);
        }
        verifyNoInteractions(repository);
    }

    @Test
    void shouldRejectARadiusWithoutAnOrigin() {
        assertThatThrownBy(() -> service.search(approvedConsumer, query(null, null, 10, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldHonourAConfiguredMaximumRadius() {
        service = new DiscoveryService(repository, new DiscoveryProperties(10, 30, 50));

        assertThatThrownBy(() -> service.search(approvedConsumer, query(-33.9, 18.4, 31, 0, null)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // ── A-07: paging ─────────────────────────────────────────────────────

    @Test
    void shouldRejectPageSizesOutsideTheAllowedRangeAndNegativePages() {
        assertThatThrownBy(() -> service.search(approvedConsumer, query(null, null, null, 0, 51)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(approvedConsumer, query(null, null, null, 0, 0)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.search(approvedConsumer, query(null, null, null, -1, null)))
                .isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(repository);
    }

    @Test
    void shouldDefaultToTwentyResultsPerPageAndAcceptTheMaximum() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        service.search(approvedConsumer, query(null, null, null, 0, null));
        service.search(approvedConsumer, query(null, null, null, 0, 50));

        ArgumentCaptor<DiscoveryCriteria> captor = ArgumentCaptor.forClass(DiscoveryCriteria.class);
        verify(repository, org.mockito.Mockito.times(2)).search(captor.capture());
        assertThat(captor.getAllValues()).extracting(DiscoveryCriteria::size).containsExactly(20, 50);
    }

    // ── A-08: distance rounding ──────────────────────────────────────────

    @Test
    void shouldRoundDistanceToTheNearestWholeKilometre() {
        assertThat(DiscoveryService.roundDistanceKm(0)).isZero();
        assertThat(DiscoveryService.roundDistanceKm(400)).isZero();
        assertThat(DiscoveryService.roundDistanceKm(499)).isZero();
        assertThat(DiscoveryService.roundDistanceKm(500)).isEqualTo(1);
        assertThat(DiscoveryService.roundDistanceKm(1_400)).isEqualTo(1);
        assertThat(DiscoveryService.roundDistanceKm(1_500)).isEqualTo(2);
        assertThat(DiscoveryService.roundDistanceKm(99_600)).isEqualTo(100);
    }

    // ── Result mapping and privacy ───────────────────────────────────────

    @Test
    void shouldMapRowsWithRoundedDistanceAndComputeTotalPages() {
        UUID id = UUID.randomUUID();
        DiscoveryRow near = row(id, 2_400.0);
        DiscoveryRow noOrigin = row(UUID.randomUUID(), null);
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(near, noOrigin), 41));

        DiscoveryPage page = service.search(approvedConsumer, query(-33.9, 18.4, null, 1, 20));

        assertThat(page.page()).isEqualTo(1);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(41);
        assertThat(page.totalPages()).isEqualTo(3);
        assertThat(page.content().get(0).id()).isEqualTo(id);
        assertThat(page.content().get(0).distanceKm()).isEqualTo(2);
        assertThat(page.content().get(1).distanceKm()).isNull();
    }

    @Test
    void shouldReportZeroPagesWhenNothingMatches() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        assertThat(service.search(approvedConsumer, query(null, null, null, 0, null)).totalPages()).isZero();
    }

    @Test
    void shouldPassFiltersAndTheOriginToTheRepository() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));
        Instant before = Instant.parse("2030-01-01T00:00:00Z");

        service.search(approvedConsumer, new DiscoveryQuery(-33.9249, 18.4241, 5, FoodCategory.BAKERY,
                DeliveryArrangement.FREE_DELIVERY, before, 2, 10));

        DiscoveryCriteria criteria = captureCriteria();
        assertThat(criteria.isSpatial()).isTrue();
        assertThat(criteria.origin().latitude()).isEqualTo(-33.9249);
        assertThat(criteria.origin().longitude()).isEqualTo(18.4241);
        assertThat(criteria.radiusMetres()).isEqualTo(5_000.0);
        assertThat(criteria.category()).isEqualTo(FoodCategory.BAKERY);
        assertThat(criteria.delivery()).isEqualTo(DeliveryArrangement.FREE_DELIVERY);
        assertThat(criteria.collectBefore()).isEqualTo(before);
        assertThat(criteria.page()).isEqualTo(2);
        assertThat(criteria.size()).isEqualTo(10);
    }

    @Test
    void shouldSearchWithoutAnOriginAsANonSpatialBrowse() {
        when(repository.search(any())).thenReturn(new DiscoverySearchResult(List.of(), 0));

        service.search(approvedConsumer, query(null, null, null, 0, null));

        assertThat(captureCriteria().isSpatial()).isFalse();
    }

    @Test
    void shouldNotExposeAddressOrCoordinatesInTheResultTypes() {
        assertThat(DiscoveryResult.class.getRecordComponents())
                .extracting(c -> c.getName())
                .doesNotContain("latitude", "longitude", "location", "exactAddress", "address", "organisationId");
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private DiscoveryCriteria captureCriteria() {
        ArgumentCaptor<DiscoveryCriteria> captor = ArgumentCaptor.forClass(DiscoveryCriteria.class);
        verify(repository).search(captor.capture());
        return captor.getValue();
    }

    private DiscoveryQuery query(Double lat, Double lon, Integer radiusKm, int page, Integer size) {
        return new DiscoveryQuery(lat, lon, radiusKm, null, null, null, page, size);
    }

    private DiscoveryRow row(UUID id, Double distanceMetres) {
        return new DiscoveryRow(id, "Bread", FoodCategory.BAKERY, 12, "loaves",
                Instant.now().plusSeconds(3600), "Cape Town", DeliveryArrangement.COLLECTION,
                BigDecimal.ZERO, distanceMetres);
    }

    private Organisation organisation(PlatformRole role, OrganisationStatus status) {
        Organisation org = new Organisation("Org", null, role, "o@test.example", null, null, null, "CT", "ZA");
        org.transitionTo(status);
        ReflectionTestUtils.setField(org, "id", UUID.randomUUID());
        return org;
    }
}
