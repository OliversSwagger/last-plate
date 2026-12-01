package za.co.y2ih.lastplate.modules.discovery.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodeCandidate;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodePurpose;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodeRateLimiter;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProperties;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingProvider;
import za.co.y2ih.lastplate.infrastructure.geocoding.InvalidGeocodeQueryException;
import za.co.y2ih.lastplate.infrastructure.geocoding.RateLimitExceededException;
import za.co.y2ih.lastplate.modules.identity.domain.model.User;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.util.List;
import java.util.Set;

/**
 * Turns a typed address into candidate positions for the user to confirm.
 *
 * <p>Deliberately not transactional: the provider call can be slow and must never hold a database
 * connection. Nothing here writes to the database. The address text, labels and coordinates are
 * never logged.</p>
 */
@Service
public class AddressSearchService {

    static final int MAX_QUERY_LENGTH = 200;

    /** Place types that identify a specific address rather than a street, locality or postal code. */
    private static final Set<String> ADDRESS_PLACE_TYPES =
            Set.of("PointAddress", "InterpolatedAddress", "SecondaryAddress");

    private static final Logger log = LoggerFactory.getLogger(AddressSearchService.class);

    private final GeocodingProvider geocodingProvider;
    private final GeocodeRateLimiter rateLimiter;
    private final GeocodingProperties properties;

    public AddressSearchService(GeocodingProvider geocodingProvider,
                                GeocodeRateLimiter rateLimiter,
                                GeocodingProperties properties) {
        this.geocodingProvider = geocodingProvider;
        this.rateLimiter = rateLimiter;
        this.properties = properties;
    }

    /**
     * @param organisation the caller's organisation (role and approval are checked here)
     * @param user         the caller (rate limiting is per user)
     * @param query        the typed address
     * @param purpose      LISTING_LOCATION for approved providers, SEARCH_ORIGIN for approved consumers
     */
    public List<AddressMatch> search(Organisation organisation, User user, String query, GeocodePurpose purpose) {
        requireAllowed(organisation, purpose);

        String trimmed = query == null ? "" : query.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidGeocodeQueryException("Address must not be blank");
        }
        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new InvalidGeocodeQueryException("Address must not exceed " + MAX_QUERY_LENGTH + " characters");
        }

        if (!rateLimiter.tryAcquire(user.getId())) {
            log.warn("Address search rate limit reached for user {}", user.getId());
            throw new RateLimitExceededException();
        }

        List<GeocodeCandidate> candidates = geocodingProvider.geocode(trimmed, purpose);
        log.info("Address search by user {} ({}) returned {} candidate(s)", user.getId(), purpose, candidates.size());
        return candidates.stream()
                .map(candidate -> new AddressMatch(candidate, isLowConfidence(candidate)))
                .toList();
    }

    private boolean isLowConfidence(GeocodeCandidate candidate) {
        boolean weakScore = candidate.matchScore() != null
                && candidate.matchScore() < properties.lowConfidenceThreshold();
        boolean notAnAddress = candidate.placeType() == null
                || !ADDRESS_PLACE_TYPES.contains(candidate.placeType());
        return weakScore || notAnAddress;
    }

    private void requireAllowed(Organisation organisation, GeocodePurpose purpose) {
        PlatformRole requiredRole = purpose == GeocodePurpose.LISTING_LOCATION
                ? PlatformRole.SERVICE_PROVIDER
                : PlatformRole.SERVICE_CONSUMER;
        if (organisation.getPlatformRole() != requiredRole
                || organisation.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Address search is not available for this organisation and purpose");
        }
    }
}
