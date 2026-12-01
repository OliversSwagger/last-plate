package za.co.y2ih.lastplate.infrastructure.geocoding;

import java.util.List;

/**
 * Default provider. Makes no network call and needs no AWS credentials, so the application builds,
 * starts and is tested without AWS. Selected when {@code geocoding.provider} is {@code disabled}.
 */
public class DisabledGeocodingProvider implements GeocodingProvider {

    @Override
    public List<GeocodeCandidate> geocode(String addressText, GeocodePurpose purpose) {
        throw new GeocodingUnavailableException("Address search is not enabled in this environment");
    }
}
