package za.co.y2ih.lastplate.infrastructure.geocoding;

/** A user made too many geocoding requests in the rate-limit window. Returned as 429. */
public class RateLimitExceededException extends RuntimeException {

    public RateLimitExceededException() {
        super("Too many address searches. Please wait a moment and try again.");
    }
}
