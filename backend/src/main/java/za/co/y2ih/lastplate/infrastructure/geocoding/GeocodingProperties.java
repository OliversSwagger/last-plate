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

    public record Aws(@DefaultValue("eu-west-1") String region) {
    }

    public record RateLimit(@DefaultValue("20") int requestsPerMinute) {
    }
}
