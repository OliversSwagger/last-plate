package za.co.y2ih.lastplate.modules.discovery.infrastructure.persistence;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.datasource.SingleConnectionDataSource;
import org.springframework.test.context.ActiveProfiles;
import za.co.y2ih.lastplate.modules.discovery.domain.model.DiscoveryCriteria;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.GeoCoordinates;
import za.co.y2ih.lastplate.testsupport.TestDatabaseGuard;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Spec 04 task T-34 (refines test-plan D-15 and D-16): query plan and performance of the distance
 * search on about 10,000 generated listings.
 *
 * <p><b>Database safety.</b> The first statement is {@code SELECT current_database()} on the
 * connection used for everything that follows. Unless the name is exactly {@code lastplate_test}
 * the test is skipped before anything is modified. The datasource URL is deliberately not used.</p>
 *
 * <p><b>Fixture isolation.</b> Everything created carries a unique tag ({@code perf-<uuid>}). All
 * statements run on one auto-commit connection, so every fixture row is committed and visible to
 * the cleanup. Cleanup runs in a {@code finally} block, deletes only rows with this tag, and does
 * not hide the original failure.</p>
 *
 * <p><b>Evidence.</b> Plans are taken under normal planner settings. The {@code enable_seqscan =
 * off} run is supporting evidence only. Output goes to the console and to
 * {@code target/discovery-query-plans.txt}.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class DiscoveryQueryPlanTest {

    private static final int LISTING_COUNT = 10_000;
    private static final double SELECTIVE_SANITY_LIMIT_MS = 2_000;
    private static final double TARGET_MS = 300;
    private static final Pattern EXECUTION_TIME = Pattern.compile("Execution Time: ([0-9.]+) ms");
    private static final String INDEX_NAME = "idx_food_listings_location";

    // Cape Town city centre: inside the dense generated cluster
    private static final GeoCoordinates DENSE_ORIGIN = new GeoCoordinates(-33.9249, 18.4241);

    @Autowired private DataSource dataSource;
    @Autowired private DiscoverySearchRepository repository;

    @Test
    void shouldVerifyTheGistIndexAndPerformanceOnGeneratedData() throws Throwable {
        try (Connection connection = dataSource.getConnection()) {
            // All fixture work, ANALYZE, EXPLAIN and cleanup use this one auto-commit connection
            connection.setAutoCommit(true);
            JdbcTemplate jdbc = new JdbcTemplate(new SingleConnectionDataSource(connection, true));
            NamedParameterJdbcTemplate named = new NamedParameterJdbcTemplate(jdbc);

            // SAFEGUARD 1: the server must report exactly lastplate_test before anything is modified
            String database = jdbc.queryForObject("SELECT current_database()", String.class);
            TestDatabaseGuard.assumePermitted(database);

            // SAFEGUARD 2: unique tag, cleanup in finally, only tagged rows deleted
            String tag = "perf-" + UUID.randomUUID();
            UUID organisationId = UUID.randomUUID();
            String organisationEmail = tag + "@example.test";

            Throwable failure = null;
            try {
                seedFixture(jdbc, tag, organisationId, organisationEmail);
                jdbc.execute("ANALYZE food_listings");
                verifyPlans(connection, jdbc, named, database, tag);
            } catch (Throwable t) {
                failure = t;
                throw t;
            } finally {
                Throwable cleanupError = cleanUp(jdbc, dataSource, tag, organisationId, organisationEmail);
                if (cleanupError != null) {
                    if (failure != null) {
                        failure.addSuppressed(cleanupError);
                    } else {
                        throw new AssertionError("Fixture cleanup failed for tag " + tag
                                + ". Remove leftovers by hand: DELETE FROM food_listings WHERE title LIKE '"
                                + tag + "-%'; DELETE FROM organisations WHERE contact_email = '"
                                + organisationEmail + "';", cleanupError);
                    }
                }
            }
        }
    }

    // ── Fixture ──────────────────────────────────────────────────────────

    private void seedFixture(JdbcTemplate jdbc, String tag, UUID organisationId, String email) {
        jdbc.update("""
                INSERT INTO organisations (id, name, platform_role, status, contact_email, city, country)
                VALUES (?, CAST(? AS text), CAST('SERVICE_PROVIDER' AS organisation_platform_role),
                        CAST('APPROVED' AS organisation_status), CAST(? AS text), 'Perfville', 'South Africa')
                """, organisationId, "Perf fixture " + tag, email);

        // About 60% of the listings are in a dense cluster around Cape Town, the rest spread across
        // the country. Mixed statuses, categories and delivery arrangements; some without a
        // location, some past their deadline, some with nothing remaining.
        jdbc.update("""
                INSERT INTO food_listings (id, organisation_id, title, category, quantity_available,
                    quantity_reserved, unit_of_measurement, collection_deadline, location_city,
                    location_country, exact_address, delivery_arrangement, status, location)
                SELECT gen_random_uuid(), ?, CAST(? AS text) || '-' || g,
                       CAST((ARRAY['PREPARED_MEALS','FRESH_PRODUCE','BAKERY','DAIRY','MEAT_AND_FISH',
                                   'DRY_GOODS','BEVERAGES','OTHER'])[1 + g % 8] AS food_category),
                       10,
                       CASE WHEN g % 25 = 0 THEN 10 ELSE 0 END,
                       'portions',
                       now() + CASE WHEN g % 20 = 0 THEN interval '-1 day' ELSE interval '2 days' END,
                       'Perfville', 'South Africa', 'Private address ' || g,
                       CAST((ARRAY['COLLECTION','FREE_DELIVERY','PAID_DELIVERY'])[1 + g % 3]
                            AS delivery_arrangement),
                       CAST(CASE WHEN g % 10 = 0 THEN 'DRAFT'
                                 WHEN g % 15 = 0 THEN 'WITHDRAWN'
                                 ELSE 'AVAILABLE' END AS listing_status),
                       CASE WHEN g % 12 = 0 THEN NULL
                            ELSE CAST(ST_SetSRID(ST_MakePoint(p.lon, p.lat), 4326) AS geography) END
                FROM generate_series(1, ?) AS g
                CROSS JOIN LATERAL (
                    SELECT CASE WHEN g % 5 < 3 THEN 18.0 + random() ELSE 17.0 + random() * 14.0 END AS lon,
                           CASE WHEN g % 5 < 3 THEN -34.4 + random() ELSE -34.5 + random() * 11.5 END AS lat
                ) p
                """, organisationId, tag, LISTING_COUNT);
    }

    /** Deletes only this test's rows. Returns the first problem, or null when everything was removed. */
    private Throwable cleanUp(JdbcTemplate jdbc, DataSource dataSource, String tag,
                              UUID organisationId, String email) {
        Throwable problem = deleteTagged(jdbc, tag, organisationId, email);
        if (problem != null) {
            // The guarded connection may be unusable; retry once on a fresh connection. The database
            // was already verified, and the statements are scoped to this tag.
            Throwable retryProblem = deleteTagged(new JdbcTemplate(dataSource), tag, organisationId, email);
            if (retryProblem == null) {
                return null;
            }
            problem.addSuppressed(retryProblem);
        }
        return problem;
    }

    private Throwable deleteTagged(JdbcTemplate jdbc, String tag, UUID organisationId, String email) {
        Throwable problem = null;
        try {
            jdbc.update("DELETE FROM food_listings WHERE organisation_id = ? AND title LIKE ?",
                    organisationId, tag + "-%");
        } catch (Throwable t) {
            problem = t;
        }
        try {
            jdbc.update("DELETE FROM organisations WHERE id = ? AND contact_email = ?", organisationId, email);
        } catch (Throwable t) {
            if (problem == null) {
                problem = t;
            } else {
                problem.addSuppressed(t);
            }
        }
        try {
            Integer listings = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM food_listings WHERE title LIKE ?", Integer.class, tag + "-%");
            Integer organisations = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM organisations WHERE contact_email = ?", Integer.class, email);
            if ((listings != null && listings > 0) || (organisations != null && organisations > 0)) {
                AssertionError left = new AssertionError("Rows with tag " + tag + " remain: listings="
                        + listings + ", organisations=" + organisations);
                if (problem == null) {
                    problem = left;
                } else {
                    problem.addSuppressed(left);
                }
            }
        } catch (Throwable t) {
            if (problem == null) {
                problem = t;
            } else {
                problem.addSuppressed(t);
            }
        }
        return problem;
    }

    // ── Verification ─────────────────────────────────────────────────────

    private record PlanCase(String name, DiscoveryCriteria criteria, boolean selective) {
    }

    private void verifyPlans(Connection connection, JdbcTemplate jdbc, NamedParameterJdbcTemplate named,
                             String database, String tag) throws Exception {
        StringBuilder report = new StringBuilder();
        report.append("Discovery query plan evidence (T-34)\n");
        report.append("Date: ").append(Instant.now()).append('\n');
        report.append("Database: ").append(database).append('\n');
        report.append(jdbc.queryForObject("SELECT version()", String.class)).append('\n');
        report.append("PostGIS: ").append(jdbc.queryForObject("SELECT PostGIS_Version()", String.class)).append('\n');
        Map<String, Object> counts = jdbc.queryForMap(
                "SELECT COUNT(*) AS total, COUNT(location) AS with_location, "
                        + "COUNT(*) FILTER (WHERE status = 'AVAILABLE') AS available "
                        + "FROM food_listings WHERE title LIKE ?", tag + "-%");
        report.append("Fixture rows: ").append(counts).append('\n');
        report.append("Planner settings: defaults (no enable_* overrides) for the primary evidence\n\n");

        // ── Separate availability check: independent of the planner's choice ──
        Map<String, Object> index = jdbc.queryForMap(
                "SELECT i.indisvalid AS valid, i.indisready AS ready, am.amname AS method "
                        + "FROM pg_index i JOIN pg_class c ON c.oid = i.indexrelid "
                        + "JOIN pg_am am ON am.oid = c.relam WHERE c.relname = ?", INDEX_NAME);
        report.append("Index availability (catalog): ").append(index).append("\n\n");
        assertThat(index.get("method")).as("index access method").isEqualTo("gist");
        assertThat(index.get("valid")).as("index is valid").isEqualTo(true);
        assertThat(index.get("ready")).as("index is ready").isEqualTo(true);

        Instant now = Instant.now();
        List<PlanCase> cases = List.of(
                new PlanCase("selective 5 km", spatial(5_000, null, now), true),
                new PlanCase("default 25 km", spatial(25_000, null, now), false),
                new PlanCase("broad 100 km", spatial(100_000, null, now), false),
                new PlanCase("selective 5 km + category BAKERY", spatial(5_000, FoodCategory.BAKERY, now), true),
                new PlanCase("non-spatial browse (comparison)", browse(now), false));

        List<String> findings = new ArrayList<>();
        for (PlanCase planCase : cases) {
            DiscoverySearchRepository.SqlQuery query = repository.buildSearchQuery(planCase.criteria());
            String explain = "EXPLAIN (ANALYZE, BUFFERS) " + query.sql();

            // Warm-up run so the recorded run is not dominated by cold caches (not recorded)
            named.queryForList(explain, query.parameters(), String.class);

            // PRIMARY EVIDENCE: normal planner settings
            String plan = String.join("\n", named.queryForList(explain, query.parameters(), String.class));
            boolean naturalGist = plan.contains(INDEX_NAME);
            double executionMs = executionTime(plan);

            // SUPPORTING DIAGNOSTIC ONLY: enable_seqscan = off inside a rolled-back transaction
            DiagnosticResult diagnostic = runWithSeqScanOff(connection, named, query, explain);

            // Same query, same ids, with and without the override, and through the repository itself
            List<UUID> idsNormal = ids(named, query);
            boolean sameAsOverride = idsNormal.equals(diagnostic.ids());
            List<UUID> viaRepository = repository.search(planCase.criteria()).rows().stream()
                    .map(r -> r.id()).toList();
            boolean sameAsRepository = idsNormal.equals(viaRepository);

            report.append("=== ").append(planCase.name()).append(" ===\n");
            report.append("PRIMARY (normal planner settings)\n");
            report.append("  GiST index chosen naturally: ").append(naturalGist).append('\n');
            report.append("  Execution time: ").append(executionMs).append(" ms (target ")
                    .append(TARGET_MS).append(" ms)\n");
            report.append(plan).append("\n");
            report.append("SUPPORTING EVIDENCE ONLY (SET LOCAL enable_seqscan = off)\n");
            report.append("  GiST index usable: ").append(diagnostic.plan().contains(INDEX_NAME)).append('\n');
            report.append("  Execution time: ").append(executionTime(diagnostic.plan())).append(" ms\n");
            report.append(diagnostic.plan()).append("\n");
            report.append("Result ids identical with and without the override: ").append(sameAsOverride).append('\n');
            report.append("Result ids identical through the repository: ").append(sameAsRepository).append("\n\n");

            // Correctness alongside performance
            assertThat(sameAsOverride).as("%s: results must not depend on the planner override", planCase.name()).isTrue();
            assertThat(sameAsRepository).as("%s: repository results must match the EXPLAINed query", planCase.name()).isTrue();

            if (planCase.selective()) {
                // Natural selection is the criterion. A pass only under the override is a finding, not a pass.
                if (!naturalGist) {
                    findings.add(planCase.name() + ": the planner did not choose " + INDEX_NAME
                            + " under normal settings (index usable with enable_seqscan=off: "
                            + diagnostic.plan().contains(INDEX_NAME) + ")");
                }
                if (executionMs > SELECTIVE_SANITY_LIMIT_MS) {
                    findings.add(planCase.name() + ": execution " + executionMs + " ms exceeds the "
                            + SELECTIVE_SANITY_LIMIT_MS + " ms sanity limit");
                }
            }
        }

        // Evidence is written before assertions on the findings so a failing run still leaves the plans behind
        report.append(findings.isEmpty() ? "FINDINGS: none\n" : "FINDINGS:\n- " + String.join("\n- ", findings) + "\n");
        System.out.println(report);
        Path file = Path.of("target", "discovery-query-plans.txt");
        Files.createDirectories(file.getParent());
        Files.writeString(file, report.toString());

        assertThat(findings).as("T-34 findings (see %s)", file).isEmpty();
    }

    private record DiagnosticResult(String plan, List<UUID> ids) {
    }

    /** Runs the query with sequential scans disabled inside a transaction that is always rolled back. */
    private DiagnosticResult runWithSeqScanOff(Connection connection, NamedParameterJdbcTemplate named,
                                               DiscoverySearchRepository.SqlQuery query, String explain)
            throws Exception {
        connection.setAutoCommit(false);
        try (Statement statement = connection.createStatement()) {
            statement.execute("SET LOCAL enable_seqscan = off");
            String plan = String.join("\n", named.queryForList(explain, query.parameters(), String.class));
            List<UUID> ids = ids(named, query);
            return new DiagnosticResult(plan, ids);
        } finally {
            // SET LOCAL ends with the transaction; roll back and return the connection to auto-commit
            connection.rollback();
            connection.setAutoCommit(true);
        }
    }

    private List<UUID> ids(NamedParameterJdbcTemplate named, DiscoverySearchRepository.SqlQuery query) {
        return named.query(query.sql(), query.parameters(), (rs, rowNum) -> rs.getObject("id", UUID.class));
    }

    private double executionTime(String plan) {
        Matcher matcher = EXECUTION_TIME.matcher(plan);
        return matcher.find() ? Double.parseDouble(matcher.group(1)) : Double.NaN;
    }

    private DiscoveryCriteria spatial(double radiusMetres, FoodCategory category, Instant now) {
        return new DiscoveryCriteria(DENSE_ORIGIN, radiusMetres, category, null, null, now, 0, 50);
    }

    private DiscoveryCriteria browse(Instant now) {
        return new DiscoveryCriteria(null, 0, null, null, null, now, 0, 50);
    }
}
