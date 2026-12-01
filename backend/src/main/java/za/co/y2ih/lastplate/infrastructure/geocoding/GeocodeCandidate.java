package za.co.y2ih.lastplate.infrastructure.geocoding;

/**
 * One address match returned by a geocoding provider. Contains no provider-specific types.
 *
 * @param label       formatted address to show the user
 * @param latitude    WGS 84 latitude
 * @param longitude   WGS 84 longitude
 * @param matchScore  overall match quality 0.0..1.0, or null when the provider gives none
 * @param placeType   provider's place type (for example PointAddress, Street, Locality), or null
 * @param locality    city or locality, or null
 * @param postalCode  postal code, or null
 */
public record GeocodeCandidate(
        String label,
        double latitude,
        double longitude,
        Double matchScore,
        String placeType,
        String locality,
        String postalCode) {
}
