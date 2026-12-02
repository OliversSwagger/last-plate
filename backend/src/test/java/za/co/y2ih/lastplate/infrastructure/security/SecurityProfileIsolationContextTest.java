package za.co.y2ih.lastplate.infrastructure.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * With the normal (non-local) profiles the application must have exactly one security chain, the
 * production one, and nothing from the local development setup. Uses the real application context
 * on the test profile, so it needs the test database like the other integration tests.
 */
@SpringBootTest
@ActiveProfiles("test")
class SecurityProfileIsolationContextTest {

    @Autowired private ApplicationContext context;

    @Test
    void shouldHaveOnlyTheProductionSecurityChainUnderTheTestProfile() {
        assertThat(context.getBeansOfType(SecurityConfiguration.class)).hasSize(1);
        assertThat(context.getBeansOfType(LocalSecurityConfiguration.class)).isEmpty();
        assertThat(context.containsBean("securityFilterChain")).isTrue();
        assertThat(context.containsBean("localSecurityFilterChain")).isFalse();
        assertThat(context.getBeansOfType(SecurityFilterChain.class))
                .as("no competing SecurityFilterChain beans")
                .hasSize(1);
    }

    @Test
    void shouldNotRegisterTheDevUserFilterAsABean() {
        assertThat(context.getBeanNamesForType(LocalDevUserFilter.class)).isEmpty();
    }

    @Test
    void shouldNotApplyTheLoopbackBindingOutsideTheLocalProfile() {
        // The loopback-only setting belongs to the local profile and must not leak into other profiles
        assertThat(context.getEnvironment().getProperty("server.address")).isNull();
    }
}
