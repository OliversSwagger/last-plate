package za.co.y2ih.lastplate.infrastructure.geocoding;

/**
 * The address text cannot be geocoded (blank, too long or rejected by the provider).
 * Extends {@link IllegalArgumentException} so it is returned as 400 Bad Request.
 */
public class InvalidGeocodeQueryException extends IllegalArgumentException {

    public InvalidGeocodeQueryException(String message) {
        super(message);
    }
}
