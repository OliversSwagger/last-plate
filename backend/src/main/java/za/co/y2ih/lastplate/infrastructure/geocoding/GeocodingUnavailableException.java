package za.co.y2ih.lastplate.infrastructure.geocoding;

/** The geocoding provider cannot serve the request (disabled, outage, throttling, access denied, timeout). */
public class GeocodingUnavailableException extends RuntimeException {

    public GeocodingUnavailableException(String message) {
        super(message);
    }

    public GeocodingUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
