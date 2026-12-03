package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.geoplaces.GeoPlacesClient;
import software.amazon.awssdk.services.geoplaces.model.Address;
import software.amazon.awssdk.services.geoplaces.model.GeocodeIntendedUse;
import software.amazon.awssdk.services.geoplaces.model.GeocodeRequest;
import software.amazon.awssdk.services.geoplaces.model.GeocodeResponse;
import software.amazon.awssdk.services.geoplaces.model.GeocodeResultItem;
import software.amazon.awssdk.services.geoplaces.model.ValidationException;

import java.util.ArrayList;
import java.util.List;

/**
 * Amazon Location Service Places (Geocode) adapter. The only class that uses AWS SDK types.
 *
 * <p>Results for {@link GeocodePurpose#LISTING_LOCATION} are stored by the application, so the
 * request uses {@code IntendedUse=Storage} as the provider terms require. Search origins use
 * {@code SingleUse} and are never stored.</p>
 *
 * <p>Privacy: the address text, labels and coordinates are never logged. The optional API key is a
 * secret and is never logged, echoed in a message or kept in an exception chain.</p>
 */
public class AmazonLocationGeocodingProvider implements GeocodingProvider {

    static final int MAX_QUERY_LENGTH = 200;
    static final int MAX_RESULTS = 5;
    static final String COUNTRY_FILTER = "ZA";

    private static final Logger log = LoggerFactory.getLogger(AmazonLocationGeocodingProvider.class);

    private final GeoPlacesClient client;
    /** Optional Amazon Location API key (local development), or null. A secret: never log or echo it. */
    private final String apiKey;

    public AmazonLocationGeocodingProvider(GeoPlacesClient client) {
        this(client, null);
    }

    public AmazonLocationGeocodingProvider(GeoPlacesClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey == null || apiKey.isBlank() ? null : apiKey.trim();
    }

    @Override
    public List<GeocodeCandidate> geocode(String addressText, GeocodePurpose purpose) {
        String query = addressText == null ? "" : addressText.trim();
        if (query.isEmpty()) {
            throw new InvalidGeocodeQueryException("Address must not be blank");
        }
        if (query.length() > MAX_QUERY_LENGTH) {
            throw new InvalidGeocodeQueryException("Address must not exceed " + MAX_QUERY_LENGTH + " characters");
        }

        GeocodeRequest.Builder requestBuilder = GeocodeRequest.builder()
                .queryText(query)
                .filter(filter -> filter.includeCountries(COUNTRY_FILTER))
                .maxResults(MAX_RESULTS)
                .language("en")
                .intendedUse(purpose == GeocodePurpose.LISTING_LOCATION
                        ? GeocodeIntendedUse.STORAGE
                        : GeocodeIntendedUse.SINGLE_USE);
        if (apiKey != null) {
            // Only when configured; otherwise the request is authorised by the client's AWS credentials
            requestBuilder.key(apiKey);
        }
        GeocodeRequest request = requestBuilder.build();

        GeocodeResponse response;
        try {
            response = client.geocode(request);
        } catch (ValidationException e) {
            // The provider rejected the input itself; not an outage
            log.warn("Geocode request rejected by provider (status {})", e.statusCode());
            throw new InvalidGeocodeQueryException("The address could not be searched. Check it and try again.");
        } catch (SdkException e) {
            // Throttling, access denied, timeouts, network and 5xx all end up here. Log the type and
            // status only: the exception message could echo the query.
            int status = e instanceof AwsServiceException ase ? ase.statusCode() : -1;
            log.error("Amazon Location geocode failed: {} (status {})", e.getClass().getSimpleName(), status);
            // With an API key configured the SDK exception is not chained: the key travels in the
            // request URL, and an HTTP-client cause could carry it into a stack trace.
            throw new GeocodingUnavailableException("Address search is temporarily unavailable",
                    apiKey == null ? e : null);
        }

        List<GeocodeCandidate> candidates = new ArrayList<>();
        for (GeocodeResultItem item : response.resultItems()) {
            toCandidate(item, candidates);
        }
        log.info("Geocode ({}) returned {} candidate(s)", purpose, candidates.size());
        return candidates;
    }

    private void toCandidate(GeocodeResultItem item, List<GeocodeCandidate> candidates) {
        List<Double> position = item.position();
        // Position is [longitude, latitude]
        if (!item.hasPosition() || position.size() < 2 || position.get(0) == null || position.get(1) == null) {
            return;
        }
        Address address = item.address();
        String label = address != null && address.label() != null ? address.label() : item.title();
        Double score = item.matchScores() != null ? item.matchScores().overall() : null;
        candidates.add(new GeocodeCandidate(
                label,
                position.get(1),
                position.get(0),
                score,
                item.placeTypeAsString(),
                address != null ? address.locality() : null,
                address != null ? address.postalCode() : null));
    }
}
