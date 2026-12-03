package za.co.y2ih.lastplate.infrastructure.geocoding;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;
import software.amazon.awssdk.auth.credentials.AnonymousCredentialsProvider;
import software.amazon.awssdk.services.geoplaces.GeoPlacesClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Spec 04 tests G-30 and G-31. Lightweight contexts with only the geocoding configuration, so no
 * database and no AWS access are needed. The AWS client is built but never invoked.
 */
class GeocodingConfigurationTest {

    /** A made-up value for tests only. It is not a real Amazon Location key. */
    private static final String FAKE_KEY = "v1.public.fake-key-for-tests-only";

    // The runner ignores the shell's environment variables. Otherwise a developer who has set
    // GEOCODING_PROVIDER or GEOCODING_API_KEY to try real address search would change what these
    // tests see, and tests that check the defaults would fail depending on which window ran them.
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(GeocodingConfiguration.class)
            .withInitializer(context -> context.getEnvironment().getPropertySources()
                    .remove(StandardEnvironment.SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME));

    @Test
    void shouldUseTheDefaultCredentialChainWhenNoApiKeyIsConfigured() {
        runner.withPropertyValues("geocoding.provider=amazon-location").run(context -> {
            assertThat(context).hasNotFailed();
            GeoPlacesClient client = context.getBean(GeoPlacesClient.class);
            assertThat(client.serviceClientConfiguration().credentialsProvider())
                    .isNotInstanceOf(AnonymousCredentialsProvider.class);
            assertThat(context.getBean(GeocodingProperties.class).aws().hasApiKey()).isFalse();
        });
    }

    @Test
    void shouldUseAnonymousCredentialsWhenAnApiKeyIsConfigured() {
        runner.withPropertyValues("geocoding.provider=amazon-location", "geocoding.aws.api-key=" + FAKE_KEY)
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    GeoPlacesClient client = context.getBean(GeoPlacesClient.class);
                    assertThat(client.serviceClientConfiguration().credentialsProvider())
                            .isInstanceOf(AnonymousCredentialsProvider.class);
                    assertThat(context.getBean(GeocodingProvider.class))
                            .isInstanceOf(AmazonLocationGeocodingProvider.class);
                });
    }

    @Test
    void shouldTreatABlankApiKeyAsNotConfigured() {
        runner.withPropertyValues("geocoding.provider=amazon-location", "geocoding.aws.api-key=   ")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(GeocodingProperties.class).aws().hasApiKey()).isFalse();
                    assertThat(context.getBean(GeoPlacesClient.class).serviceClientConfiguration().credentialsProvider())
                            .isNotInstanceOf(AnonymousCredentialsProvider.class);
                });
    }

    @Test
    void shouldHaveNoApiKeyByDefault() {
        runner.run(context -> {
            GeocodingProperties.Aws aws = context.getBean(GeocodingProperties.class).aws();
            assertThat(aws.apiKey()).isEmpty();
            assertThat(aws.hasApiKey()).isFalse();
        });
    }

    @Test
    void shouldBindTheApiKeyButNeverPrintIt() {
        runner.withPropertyValues("geocoding.aws.api-key=" + FAKE_KEY).run(context -> {
            GeocodingProperties properties = context.getBean(GeocodingProperties.class);
            assertThat(properties.aws().apiKey()).isEqualTo(FAKE_KEY);
            assertThat(properties.aws().hasApiKey()).isTrue();
            assertThat(properties.aws().toString()).doesNotContain(FAKE_KEY).contains("<set>");
            assertThat(properties.toString()).doesNotContain(FAKE_KEY);
        });
    }

    @Test
    void shouldUseTheDisabledProviderByDefaultWithoutAwsCredentials() {
        // G-30
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            GeocodingProvider provider = context.getBean(GeocodingProvider.class);
            assertThat(provider).isInstanceOf(DisabledGeocodingProvider.class);
            assertThat(context).doesNotHaveBean(GeoPlacesClient.class);
            assertThatThrownBy(() -> provider.geocode("anything", GeocodePurpose.LISTING_LOCATION))
                    .isInstanceOf(GeocodingUnavailableException.class);
        });
    }

    @Test
    void shouldUseTheDisabledProviderWhenExplicitlyConfigured() {
        runner.withPropertyValues("geocoding.provider=disabled").run(context -> {
            assertThat(context).hasNotFailed();
            assertThat(context.getBean(GeocodingProvider.class)).isInstanceOf(DisabledGeocodingProvider.class);
        });
    }

    @Test
    void shouldCreateTheAmazonProviderWhenConfigured() {
        // G-31: the client is created for the configured region; no request is made
        runner.withPropertyValues("geocoding.provider=amazon-location", "geocoding.aws.region=eu-west-1")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(GeocodingProvider.class))
                            .isInstanceOf(AmazonLocationGeocodingProvider.class);
                    assertThat(context.getBean(GeoPlacesClient.class)).isNotNull();
                    assertThat(context.getBean(GeocodingProperties.class).aws().region()).isEqualTo("eu-west-1");
                });
    }

    @Test
    void shouldBindDefaultsAndOverrides() {
        runner.withPropertyValues(
                        "geocoding.low-confidence-threshold=0.65",
                        "geocoding.rate-limit.requests-per-minute=7")
                .run(context -> {
                    GeocodingProperties properties = context.getBean(GeocodingProperties.class);
                    assertThat(properties.provider()).isEqualTo("disabled");
                    assertThat(properties.aws().region()).isEqualTo("eu-west-1");
                    assertThat(properties.lowConfidenceThreshold()).isEqualTo(0.65);
                    assertThat(properties.rateLimit().requestsPerMinute()).isEqualTo(7);
                });
    }

    @Test
    void shouldHaveNoProviderWhenTheConfiguredValueIsUnknown() {
        // An unknown value must not silently fall back to a working provider
        runner.withPropertyValues("geocoding.provider=something-else")
                .run(context -> assertThat(context).doesNotHaveBean(GeocodingProvider.class));
    }
}
