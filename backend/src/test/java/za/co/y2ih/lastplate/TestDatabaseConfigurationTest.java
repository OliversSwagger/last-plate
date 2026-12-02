package za.co.y2ih.lastplate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Fails loudly if the automated tests are not connected to the test database.
 *
 * <p>The test profile ({@code src/test/resources/application-test.yml}) hard-wires the URL and
 * user and does not read {@code DB_URL} or {@code DB_USERNAME}. Spring still lets a few other
 * sources override it, for example the environment variables {@code SPRING_DATASOURCE_URL} or
 * {@code SPRING_DATASOURCE_USERNAME}, a {@code -Dspring.datasource.url=...} option, or a leftover
 * {@code SPRING_PROFILES_ACTIVE=local} that would activate the development profile as well. This
 * test turns any of those into an immediate, explained failure instead of a silent run against
 * the development database.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class TestDatabaseConfigurationTest {

    private static final String TEST_URL = "jdbc:postgresql://localhost:5432/lastplate_test";
    private static final String TEST_USER = "lastplate_user";

    @Autowired private Environment environment;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    @Value("${spring.datasource.username}")
    private String datasourceUsername;

    @Test
    void shouldUseTheHardWiredTestDatabaseUrl() {
        assertThat(datasourceUrl)
                .as("The tests must connect to lastplate_test. If this fails, check for SPRING_DATASOURCE_URL, "
                        + "-Dspring.datasource.url or a leftover SPRING_PROFILES_ACTIVE in this shell.")
                .isEqualTo(TEST_URL);
    }

    @Test
    void shouldUseTheStandardDatabaseUser() {
        assertThat(datasourceUsername)
                .as("Check for SPRING_DATASOURCE_USERNAME or -Dspring.datasource.username in this shell.")
                .isEqualTo(TEST_USER);
    }

    @Test
    void shouldRunWithOnlyTheTestProfileActive() {
        assertThat(environment.getActiveProfiles())
                .as("Only the 'test' profile may be active. A leftover SPRING_PROFILES_ACTIVE=local "
                        + "would also load the development configuration.")
                .containsExactly("test");
    }
}
