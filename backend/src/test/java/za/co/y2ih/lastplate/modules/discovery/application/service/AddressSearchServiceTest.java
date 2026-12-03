package za.co.y2ih.lastplate.modules.discovery.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodeCandidate;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodePurpose;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodeRateLimiter;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProperties;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProvider;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingUnavailableException;
import za.co.y2ih.lastplate.infrastructure.geocoding.InvalidGeocodeQueryException;
import za.co.y2ih.lastplate.infrastructure.geocoding.RateLimitExceededException;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Spec 04 tests G-01..G-07 and G-10 for the address search application service. */
@ExtendWith(MockitoExtension.class)
class AddressSearchServiceTest {

    @Mock private GeocodingProvider provider;

    private GeocodingProperties properties;
    private User user;
    private Organisation approvedProvider;
    private Organisation approvedConsumer;

    @BeforeEach
    void setUp() {
        properties = new GeocodingProperties("disabled", new GeocodingProperties.Aws("eu-west-1", ""),
                0.80, new GeocodingProperties.RateLimit(20));
        user = new User("sub-1", "user@example.test", "User");
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        approvedProvider = organisation(PlatformRole.SERVICE_PROVIDER, OrganisationStatus.APPROVED);
        approvedConsumer = organisation(PlatformRole.SERVICE_CONSUMER, OrganisationStatus.APPROVED);
    }

    private AddressSearchService service(int requestsPerMinute) {
        return new AddressSearchService(provider,
                new GeocodeRateLimiter(requestsPerMinute, Duration.ofMinutes(1), Clock.systemUTC()), properties);
    }

    @Test
    void shouldReturnCandidatesForApprovedProviderChoosingListingLocation() {
        // G-01
        when(provider.geocode("12 Long Street", GeocodePurpose.LISTING_LOCATION))
                .thenReturn(List.of(candidate(0.97, "PointAddress")));

        List<AddressMatch> matches = service(20)
                .search(approvedProvider, user, "  12 Long Street ", GeocodePurpose.LISTING_LOCATION);

        assertThat(matches).hasSize(1);
        assertThat(matches.get(0).lowConfidence()).isFalse();
    }

    @Test
    void shouldReturnCandidatesForApprovedConsumerChoosingSearchOrigin() {
        // G-02
        when(provider.geocode("Sea Point", GeocodePurpose.SEARCH_ORIGIN))
                .thenReturn(List.of(candidate(0.9, "PointAddress")));

        assertThat(service(20).search(approvedConsumer, user, "Sea Point", GeocodePurpose.SEARCH_ORIGIN)).hasSize(1);
    }

    @Test
    void shouldRefuseWrongRoleForThePurpose() {
        // G-03
        AddressSearchService service = service(20);

        assertThatThrownBy(() -> service.search(approvedProvider, user, "x", GeocodePurpose.SEARCH_ORIGIN))
                .isInstanceOf(AccessDeniedException.class);
        assertThatThrownBy(() -> service.search(approvedConsumer, user, "x", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(provider);
    }

    @Test
    void shouldRefuseUnapprovedOrSuspendedOrganisations() {
        // G-04
        AddressSearchService service = service(20);
        for (OrganisationStatus status : List.of(OrganisationStatus.PENDING_VERIFICATION,
                OrganisationStatus.PENDING_REVIEW, OrganisationStatus.REJECTED, OrganisationStatus.SUSPENDED)) {
            Organisation org = organisation(PlatformRole.SERVICE_PROVIDER, status);
            assertThatThrownBy(() -> service.search(org, user, "x", GeocodePurpose.LISTING_LOCATION))
                    .as("status %s", status)
                    .isInstanceOf(AccessDeniedException.class);
        }
        verifyNoInteractions(provider);
    }

    @Test
    void shouldRejectBlankAndOverlongQueries() {
        // G-05
        AddressSearchService service = service(20);

        assertThatThrownBy(() -> service.search(approvedProvider, user, "   ", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> service.search(approvedProvider, user, null, GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> service.search(approvedProvider, user, "x".repeat(201), GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
        verifyNoInteractions(provider);
    }

    @Test
    void shouldPassProviderOutageToTheCaller() {
        // G-06 (service part; listing save is covered separately and never calls the provider)
        when(provider.geocode(any(), any())).thenThrow(new GeocodingUnavailableException("down"));

        assertThatThrownBy(() -> service(20).search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(GeocodingUnavailableException.class);
    }

    @Test
    void shouldRefuseWhenTheUserIsOverTheRateLimitAndNotCallTheProvider() {
        // G-07
        when(provider.geocode(any(), any())).thenReturn(List.of());
        AddressSearchService service = service(2);
        service.search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION);
        service.search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION);

        assertThatThrownBy(() -> service.search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(RateLimitExceededException.class);
        verify(provider, org.mockito.Mockito.times(2)).geocode(any(), any());
    }

    @Test
    void shouldNotUseUpRateLimitForRefusedCallers() {
        AddressSearchService service = service(1);
        assertThatThrownBy(() -> service.search(approvedConsumer, user, "x", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(AccessDeniedException.class);

        when(provider.geocode(any(), any())).thenReturn(List.of());
        // The refused call above must not have consumed the single allowed request
        assertThat(service.search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION)).isEmpty();
    }

    @Test
    void shouldFlagLowConfidenceByScoreAndByPlaceType() {
        // G-10
        when(provider.geocode(any(), any())).thenReturn(List.of(
                candidate(0.95, "PointAddress"),        // good
                candidate(0.79, "PointAddress"),        // below the 0.80 threshold
                candidate(0.99, "Locality"),            // not a specific address
                candidate(null, "InterpolatedAddress"), // no score, address type: not flagged
                candidate(0.95, null)));                // unknown type: flagged

        List<AddressMatch> matches = service(20)
                .search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION);

        assertThat(matches).extracting(AddressMatch::lowConfidence)
                .containsExactly(false, true, true, false, true);
    }

    @Test
    void shouldUseTheConfiguredThreshold() {
        properties = new GeocodingProperties("disabled", new GeocodingProperties.Aws("eu-west-1", ""),
                0.5, new GeocodingProperties.RateLimit(20));
        when(provider.geocode(any(), any())).thenReturn(List.of(candidate(0.6, "PointAddress")));

        assertThat(service(20).search(approvedProvider, user, "x", GeocodePurpose.LISTING_LOCATION).get(0).lowConfidence())
                .isFalse();
    }

    @Test
    void shouldNeverCallTheProviderWhenAuthorisationFails() {
        AddressSearchService service = service(20);

        assertThatThrownBy(() -> service.search(approvedConsumer, user, "x", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(AccessDeniedException.class);

        verify(provider, never()).geocode(any(), any());
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private Organisation organisation(PlatformRole role, OrganisationStatus status) {
        Organisation org = new Organisation("Org", null, role, "o@test.example", null, null, null, "CT", "ZA");
        org.transitionTo(status);
        ReflectionTestUtils.setField(org, "id", UUID.randomUUID());
        return org;
    }

    private GeocodeCandidate candidate(Double score, String placeType) {
        return new GeocodeCandidate("label", -33.9, 18.4, score, placeType, "Cape Town", "8001");
    }
}
