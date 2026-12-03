package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Geocoding settings ({@code geocoding.*}). No secrets: AWS credentials come from the default
 * AWS provider chain (instance role in production), never from configuration.
 *
 * @param provider                 {@code disabled} (default) or {@code amazon-location}
 * @param aws                      Amazon Location settings
 * @param lowConfidenceThreshold   candidates scoring below this are flagged for the user
 * @param rateLimit                per-user limit on geocode requests
 */
@ConfigurationProperties(prefix = "geocoding")
public record GeocodingProperties(
        @DefaultValue("disabled") String provider,
        @DefaultValue Aws aws,
        @DefaultValue("0.80") double lowConfidenceThreshold,
        @DefaultValue RateLimit rateLimit) {

    /**
     * Amazon Location settings.
     *
     * @param region  AWS region of the Amazon Location endpoint
     * @param apiKey  optional Amazon Location API key, for local development. Supplied only through the
     *                {@code GEOCODING_API_KEY} environment variable; empty by default. When set, requests
     *                are authorised by the key instead of AWS credentials. It is a secret: it is excluded
     *                from {@link #toString()} and must never be logged.
     */
    public record Aws(
            @DefaultValue("eu-west-1") String region,
            @DefaultValue("") String apiKey) {

        /** Whether an API key is configured (a blank value counts as not configured). */
        public boolean hasApiKey() {
            return apiKey != null && !apiKey.isBlank();
        }

        /** A record's default toString prints every field, so the key is deliberately left out. */
        @Override
        public String toString() {
            return "Aws[region=" + region + ", apiKey=" + (hasApiKey() ? "<set>" : "<not set>") + "]";
        }
    }

    public record RateLimit(@DefaultValue("20") int requestsPerMinute) {
    }
}
