package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.geoplaces.GeoPlacesClient;
import software.amazon.awssdk.services.geoplaces.model.GeocodeIntendedUse;
import software.amazon.awssdk.services.geoplaces.model.GeocodeRequest;
import software.amazon.awssdk.services.geoplaces.model.GeocodeResponse;
import software.amazon.awssdk.services.geoplaces.model.GeocodeResultItem;
import software.amazon.awssdk.services.geoplaces.model.ThrottlingException;
import software.amazon.awssdk.services.geoplaces.model.ValidationException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.data.Offset.offset;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Spec 04 tests G-20..G-25. A stubbed client is used, so no AWS access or credentials are needed. */
@ExtendWith(MockitoExtension.class)
class AmazonLocationGeocodingProviderTest {

    @Mock private GeoPlacesClient client;

    private AmazonLocationGeocodingProvider provider;

    @BeforeEach
    void setUp() {
        provider = new AmazonLocationGeocodingProvider(client);
    }

    @Test
    void shouldRequestStorageUseAndSouthAfricaFilterForListingLocation() {
        // G-20
        when(client.geocode(any(GeocodeRequest.class))).thenReturn(GeocodeResponse.builder().build());

        provider.geocode("  12 Long Street, Cape Town  ", GeocodePurpose.LISTING_LOCATION);

        GeocodeRequest request = capturedRequest();
        assertThat(request.queryText()).isEqualTo("12 Long Street, Cape Town");
        assertThat(request.intendedUse()).isEqualTo(GeocodeIntendedUse.STORAGE);
        assertThat(request.filter().includeCountries()).containsExactly("ZA");
        assertThat(request.maxResults()).isEqualTo(5);
        assertThat(request.language()).isEqualTo("en");
    }

    @Test
    void shouldRequestSingleUseForSearchOrigin() {
        // G-21
        when(client.geocode(any(GeocodeRequest.class))).thenReturn(GeocodeResponse.builder().build());

        provider.geocode("Sea Point", GeocodePurpose.SEARCH_ORIGIN);

        assertThat(capturedRequest().intendedUse()).isEqualTo(GeocodeIntendedUse.SINGLE_USE);
    }

    @Test
    void shouldMapPositionAsLongitudeThenLatitude() {
        // G-22: the provider returns [longitude, latitude]
        GeocodeResultItem item = GeocodeResultItem.builder()
                .position(18.4198, -33.9226)
                .placeType("PointAddress")
                .title("12 Long St")
                .address(a -> a.label("12 Long St, Cape Town, 8001, South Africa")
                        .locality("Cape Town").postalCode("8001"))
                .matchScores(m -> m.overall(0.97))
                .build();
        when(client.geocode(any(GeocodeRequest.class)))
                .thenReturn(GeocodeResponse.builder().resultItems(item).build());

        List<GeocodeCandidate> candidates = provider.geocode("12 Long Street", GeocodePurpose.LISTING_LOCATION);

        assertThat(candidates).hasSize(1);
        GeocodeCandidate candidate = candidates.get(0);
        assertThat(candidate.latitude()).isCloseTo(-33.9226, offset(1e-9));
        assertThat(candidate.longitude()).isCloseTo(18.4198, offset(1e-9));
        assertThat(candidate.label()).isEqualTo("12 Long St, Cape Town, 8001, South Africa");
        assertThat(candidate.matchScore()).isEqualTo(0.97);
        assertThat(candidate.placeType()).isEqualTo("PointAddress");
        assertThat(candidate.locality()).isEqualTo("Cape Town");
        assertThat(candidate.postalCode()).isEqualTo("8001");
    }

    @Test
    void shouldReturnEmptyListWhenNothingMatches() {
        // G-23
        when(client.geocode(any(GeocodeRequest.class))).thenReturn(GeocodeResponse.builder().build());

        assertThat(provider.geocode("zzzz nowhere", GeocodePurpose.SEARCH_ORIGIN)).isEmpty();
    }

    @Test
    void shouldTurnProviderFailuresIntoUnavailable() {
        // G-24
        when(client.geocode(any(GeocodeRequest.class)))
                .thenThrow(ThrottlingException.builder().statusCode(429).build())
                .thenThrow(AwsServiceException.builder().statusCode(403).build())
                .thenThrow(SdkClientException.create("timed out"));

        assertThatThrownBy(() -> provider.geocode("a", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(GeocodingUnavailableException.class);
        assertThatThrownBy(() -> provider.geocode("a", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(GeocodingUnavailableException.class);
        assertThatThrownBy(() -> provider.geocode("a", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(GeocodingUnavailableException.class);
    }

    @Test
    void shouldTurnProviderValidationErrorIntoInvalidQuery() {
        when(client.geocode(any(GeocodeRequest.class)))
                .thenThrow(ValidationException.builder().statusCode(400).build());

        assertThatThrownBy(() -> provider.geocode("a", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
    }

    @Test
    void shouldBuildCandidateWhenOptionalFieldsAreMissing() {
        // G-25: no match score, no address object, no postal code
        GeocodeResultItem item = GeocodeResultItem.builder()
                .position(28.0473, -26.2041)
                .title("Johannesburg")
                .build();
        when(client.geocode(any(GeocodeRequest.class)))
                .thenReturn(GeocodeResponse.builder().resultItems(item).build());

        List<GeocodeCandidate> candidates = provider.geocode("Johannesburg", GeocodePurpose.SEARCH_ORIGIN);

        assertThat(candidates).hasSize(1);
        assertThat(candidates.get(0).label()).isEqualTo("Johannesburg");
        assertThat(candidates.get(0).matchScore()).isNull();
        assertThat(candidates.get(0).postalCode()).isNull();
    }

    @Test
    void shouldSkipResultsWithoutAPosition() {
        GeocodeResultItem noPosition = GeocodeResultItem.builder().title("No position").build();
        when(client.geocode(any(GeocodeRequest.class)))
                .thenReturn(GeocodeResponse.builder().resultItems(noPosition).build());

        assertThat(provider.geocode("x", GeocodePurpose.SEARCH_ORIGIN)).isEmpty();
    }

    @Test
    void shouldRejectBlankAndOverlongQueriesWithoutCallingTheProvider() {
        assertThatThrownBy(() -> provider.geocode("   ", GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> provider.geocode(null, GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);
        assertThatThrownBy(() -> provider.geocode("x".repeat(201), GeocodePurpose.LISTING_LOCATION))
                .isInstanceOf(InvalidGeocodeQueryException.class);

        verifyNoInteractions(client);
    }

    private GeocodeRequest capturedRequest() {
        ArgumentCaptor<GeocodeRequest> captor = ArgumentCaptor.forClass(GeocodeRequest.class);
        verify(client).geocode(captor.capture());
        return captor.getValue();
    }
}
