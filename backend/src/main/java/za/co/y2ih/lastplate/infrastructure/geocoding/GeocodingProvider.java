package za.co.y2ih.lastplate.infrastructure.geocoding;

import java.util.List;

/**
 * Port for turning a typed address into candidate positions. Application code depends only on this
 * interface so the provider can be replaced. Implementations must not log the address text, the
 * returned labels or any coordinates.
 */
public interface GeocodingProvider {

    /**
     * @param addressText free-text address, 1 to 200 characters after trimming
     * @param purpose     decides whether the result may be stored
     * @return up to a handful of candidates, best match first; empty when nothing matched
     * @throws InvalidGeocodeQueryException  when the text is blank, too long or rejected by the provider
     * @throws GeocodingUnavailableException when the provider is disabled, unreachable, throttled or denies access
     */
    List<GeocodeCandidate> geocode(String addressText, GeocodePurpose purpose);
}
