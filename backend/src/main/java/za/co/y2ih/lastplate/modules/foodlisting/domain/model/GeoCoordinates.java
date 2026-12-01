package za.co.y2ih.lastplate.modules.foodlisting.domain.model;

import java.util.Optional;

/**
 * A confirmed WGS 84 position. For the MVP both values must fall inside the South Africa bounding
 * box (which also covers Lesotho and Eswatini), because every listing is in South Africa.
 *
 * <p>These are the exact collection coordinates, so they are as private as the exact address.</p>
 */
public record GeoCoordinates(double latitude, double longitude) {

    public static final double MIN_LATITUDE = -35.0;
    public static final double MAX_LATITUDE = -22.0;
    public static final double MIN_LONGITUDE = 16.0;
    public static final double MAX_LONGITUDE = 33.0;

    public GeoCoordinates {
        if (Double.isNaN(latitude) || Double.isInfinite(latitude)
                || Double.isNaN(longitude) || Double.isInfinite(longitude)) {
            throw new IllegalArgumentException("Latitude and longitude must be valid numbers");
        }
        if (latitude < -90.0 || latitude > 90.0) {
            throw new IllegalArgumentException("Latitude must be between -90 and 90");
        }
        if (longitude < -180.0 || longitude > 180.0) {
            throw new IllegalArgumentException("Longitude must be between -180 and 180");
        }
        if (latitude < MIN_LATITUDE || latitude > MAX_LATITUDE
                || longitude < MIN_LONGITUDE || longitude > MAX_LONGITUDE) {
            throw new IllegalArgumentException("Location must be within South Africa");
        }
    }

    /**
     * Builds coordinates from optional request values. Both must be supplied together or not at all.
     *
     * @return empty when neither value is supplied
     * @throws IllegalArgumentException when only one value is supplied or a value is out of range
     */
    public static Optional<GeoCoordinates> ofNullable(Double latitude, Double longitude) {
        if (latitude == null && longitude == null) {
            return Optional.empty();
        }
        if (latitude == null || longitude == null) {
            throw new IllegalArgumentException("Latitude and longitude must be supplied together");
        }
        return Optional.of(new GeoCoordinates(latitude, longitude));
    }
}
