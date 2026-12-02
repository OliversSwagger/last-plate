package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.stereotype.Component;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Profile isolation, without a Spring context: the production security configuration and the
 * local development one must never be active together, and the impersonating filter must not be a
 * bean that could be picked up elsewhere.
 */
class SecurityProfileIsolationTest {

    private static boolean activeUnder(Class<?> configuration, String... activeProfiles) {
        Profile profile = configuration.getAnnotation(Profile.class);
        assertThat(profile).as("%s needs a @Profile", configuration.getSimpleName()).isNotNull();
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(activeProfiles);
        return environment.acceptsProfiles(Profiles.of(profile.value()));
    }

    @Test
    void shouldActivateOnlyTheLocalConfigurationUnderTheLocalProfile() {
        assertThat(activeUnder(LocalSecurityConfiguration.class, "local")).isTrue();
        assertThat(activeUnder(SecurityConfiguration.class, "local")).isFalse();
    }

    @Test
    void shouldActivateOnlyTheProductionConfigurationUnderEveryOtherProfile() {
        for (String[] profiles : new String[][]{{}, {"test"}, {"prod"}, {"production"}, {"cloud", "aws"}}) {
            String label = String.join(",", profiles);
            assertThat(activeUnder(SecurityConfiguration.class, profiles))
                    .as("production security under profiles [%s]", label).isTrue();
            assertThat(activeUnder(LocalSecurityConfiguration.class, profiles))
                    .as("local security under profiles [%s]", label).isFalse();
        }
    }

    @Test
    void shouldNeverActivateBothConfigurationsTogether() {
        for (String[] profiles : new String[][]{{}, {"local"}, {"test"}, {"local", "test"}, {"prod"}}) {
            boolean production = activeUnder(SecurityConfiguration.class, profiles);
            boolean local = activeUnder(LocalSecurityConfiguration.class, profiles);
            assertThat(production ^ local)
                    .as("exactly one security configuration for profiles [%s]", String.join(",", profiles))
                    .isTrue();
        }
    }

    @Test
    void shouldKeepTheImpersonatingFilterOutOfComponentScanning() {
        assertThat(LocalDevUserFilter.class.isAnnotationPresent(Component.class)).isFalse();
        assertThat(LocalDevUserFilter.class.isAnnotationPresent(Configuration.class)).isFalse();
    }
}
