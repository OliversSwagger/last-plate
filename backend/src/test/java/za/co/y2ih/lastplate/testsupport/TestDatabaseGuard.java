package za.co.y2ih.lastplate.testsupport;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Safety guard for tests that create bulk data. The decision is based on the database name the
 * server itself reports ({@code SELECT current_database()}), never on the datasource URL: a URL can
 * be overridden by {@code DB_URL} and can contain "test" without being the test database.
 *
 * <p>Only the exact name {@value #PERMITTED_DATABASE} is permitted. Anything else, including
 * {@code lastplate_dev}, {@code lastplate_test_old}, {@code test}, null or blank, is refused.</p>
 */
public final class TestDatabaseGuard {

    public static final String PERMITTED_DATABASE = "lastplate_test";

    /** A step that modifies the database. */
    @FunctionalInterface
    public interface Action {
        void run() throws Exception;
    }

    private TestDatabaseGuard() {
    }

    public static boolean isPermitted(String reportedDatabaseName) {
        return PERMITTED_DATABASE.equals(reportedDatabaseName);
    }

    /**
     * Runs the action only when the database is permitted.
     *
     * @return true when the action ran, false when it was refused (the action is never invoked)
     */
    public static boolean runIfPermitted(String reportedDatabaseName, Action action) throws Exception {
        if (!isPermitted(reportedDatabaseName)) {
            return false;
        }
        action.run();
        return true;
    }

    /** Skips the calling test (JUnit assumption) unless the database is permitted. Call before any modification. */
    public static void assumePermitted(String reportedDatabaseName) {
        assumeTrue(isPermitted(reportedDatabaseName),
                "Refusing to modify database '" + reportedDatabaseName + "': only '"
                        + PERMITTED_DATABASE + "' is permitted for this test");
    }
}
