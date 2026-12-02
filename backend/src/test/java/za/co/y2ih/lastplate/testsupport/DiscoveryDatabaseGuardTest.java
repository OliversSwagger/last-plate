package za.co.y2ih.lastplate.testsupport;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.opentest4j.TestAbortedException;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Proves the T-34 database guard decides on the exact database name and never invokes the action otherwise. */
class DiscoveryDatabaseGuardTest {

    @Test
    void shouldPermitOnlyTheExactTestDatabaseName() {
        assertThat(TestDatabaseGuard.isPermitted("lastplate_test")).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"lastplate_dev", "lastplate_test_old", "test", "", " ", "LASTPLATE_TEST",
            "lastplate_test ", "postgres", "lastplate"})
    @NullSource
    void shouldRefuseAnyOtherNameAndNeverRunTheAction(String name) throws Exception {
        AtomicBoolean ran = new AtomicBoolean(false);

        boolean result = TestDatabaseGuard.runIfPermitted(name, () -> ran.set(true));

        assertThat(result).isFalse();
        assertThat(ran).as("the fixture action must not run against '%s'", name).isFalse();
        assertThat(TestDatabaseGuard.isPermitted(name)).isFalse();
    }

    @Test
    void shouldRunTheActionForTheTestDatabase() throws Exception {
        AtomicBoolean ran = new AtomicBoolean(false);

        boolean result = TestDatabaseGuard.runIfPermitted("lastplate_test", () -> ran.set(true));

        assertThat(result).isTrue();
        assertThat(ran).isTrue();
    }

    @Test
    void shouldSkipTheCallingTestForAWrongDatabase() {
        assertThatThrownBy(() -> TestDatabaseGuard.assumePermitted("lastplate_dev"))
                .isInstanceOf(TestAbortedException.class)
                .hasMessageContaining("lastplate_dev");
    }

    @Test
    void shouldNotSkipForTheTestDatabase() {
        TestDatabaseGuard.assumePermitted("lastplate_test");
    }
}
