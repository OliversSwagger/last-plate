package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.geoplaces.GeoPlacesClient;
import software.amazon.awssdk.services.geoplaces.GeoPlacesClientBuilder;

import java.time.Clock;
import java.time.Duration;

/**
 * Selects the geocoding provider with {@code geocoding.provider}:
 * {@code disabled} (default, no AWS needed) or {@code amazon-location}.
 * An unknown value leaves no provider bean, so the application fails at startup with a clear message.
 */
@Configuration
@EnableConfigurationProperties(GeocodingProperties.class)
public class GeocodingConfiguration {

    @Bean
    @ConditionalOnProperty(name = "geocoding.provider", havingValue = "disabled", matchIfMissing = true)
    public GeocodingProvider disabledGeocodingProvider() {
        return new DisabledGeocodingProvider();
    }

    /**
     * Without an API key, credentials come from the default AWS provider chain (the instance role in
     * production) and are resolved when a request is made, not when the client is built.
     *
     * <p>With an API key (local development), the key authorises each request, so the client sends it
     * unsigned: {@link AnonymousCredentialsProvider} stops the SDK from signing with AWS credentials.</p>
     */
    @Bean(destroyMethod = "close")
    @ConditionalOnProperty(name = "geocoding.provider", havingValue = "amazon-location")
    public GeoPlacesClient geoPlacesClient(GeocodingProperties properties) {
        GeoPlacesClientBuilder builder = GeoPlacesClient.builder()
                .region(Region.of(properties.aws().region()))
                .overrideConfiguration(ClientOverrideConfiguration.builder()
                        .apiCallTimeout(Duration.ofSeconds(5))
                        .apiCallAttemptTimeout(Duration.ofSeconds(2))
                        .build());
        if (properties.aws().hasApiKey()) {
            builder.credentialsProvider(AnonymousCredentialsProvider.create());
        }
        return builder.build();
    }

    @Bean
    @ConditionalOnProperty(name = "geocoding.provider", havingValue = "amazon-location")
    public GeocodingProvider amazonLocationGeocodingProvider(GeoPlacesClient client, GeocodingProperties properties) {
        return new AmazonLocationGeocodingProvider(client, properties.aws().apiKey());
    }

    @Bean
    public GeocodeRateLimiter geocodeRateLimiter(GeocodingProperties properties) {
        return new GeocodeRateLimiter(
                properties.rateLimit().requestsPerMinute(), Duration.ofMinutes(1), Clock.systemUTC());
    }
}
