package za.co.y2ih.lastplate.modules.donation.application.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;
import za.co.y2ih.lastplate.modules.donation.infrastructure.persistence.DonationRequestRepository;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;
import za.co.y2ih.lastplate.modules.organisation.infrastructure.persistence.OrganisationRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Proves that simultaneous approvals cannot reserve more than the available quantity.
 *
 * <p>Runs against a real PostgreSQL database (the {@code test} profile, default
 * {@code lastplate_test}). Each thread calls {@link DonationRequestService#approveRequest}
 * through the Spring proxy, so every call has its own real transaction and the
 * pessimistic row lock on the listing is exercised for real.</p>
 *
 * <p>The test writes and then deletes its own rows. As a safeguard it is skipped unless the
 * datasource URL points at a database whose name contains "test", so it can never touch
 * the development database.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class QuantityReservationConcurrencyTest {

    private static final String EMAIL_PREFIX = "concurrency-test-";
    private static final long TIMEOUT_SECONDS = 60;

    @Autowired private DonationRequestService donationRequestService;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private DonationRequestRepository requestRepository;
    @Autowired private JdbcTemplate jdbcTemplate;

    @Value("${spring.datasource.url}")
    private String datasourceUrl;

    private final List<UUID> organisationIds = new ArrayList<>();
    private final List<UUID> listingIds = new ArrayList<>();

    @BeforeEach
    void requireTestDatabase() {
        assumeTrue(datasourceUrl.toLowerCase().contains("test"),
                "Concurrency test only runs against a database whose URL contains 'test'");
    }

    @AfterEach
    void cleanUp() {
        // Children first, because of foreign keys. Only rows created by this test are removed.
        for (UUID listingId : listingIds) {
            jdbcTemplate.update("DELETE FROM handovers WHERE listing_id = ?", listingId);
            jdbcTemplate.update("DELETE FROM donation_requests WHERE listing_id = ?", listingId);
            jdbcTemplate.update("DELETE FROM food_listings WHERE id = ?", listingId);
        }
        for (UUID organisationId : organisationIds) {
            jdbcTemplate.update("DELETE FROM organisations WHERE id = ?", organisationId);
        }
        jdbcTemplate.update("DELETE FROM notifications WHERE recipient_email LIKE ?", EMAIL_PREFIX + "%");
        listingIds.clear();
        organisationIds.clear();
    }

    @Test
    void shouldNotReserveMoreThanAvailableWhenRequestsExceedQuantity() throws Exception {
        // Arrange: 10 available, 8 consumers each asking for 4. At most 2 can fit (8 <= 10 < 12).
        Scenario scenario = arrange(10, 8, 4);

        // Act
        Outcome outcome = approveAllConcurrently(scenario);

        // Assert
        assertThat(outcome.unexpectedFailures()).isEmpty();
        assertThat(outcome.successes()).isEqualTo(2);
        assertThat(outcome.rejectedForQuantity()).isEqualTo(6);
        assertReservationConsistent(scenario, 8);

        FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
        assertThat(listing.getQuantityRemaining()).isEqualTo(2);
        assertThat(listing.getStatus()).isEqualTo(ListingStatus.AVAILABLE);
    }

    @Test
    void shouldFullyReserveButNeverOverReserveWhenRequestsExactlyFillQuantity() throws Exception {
        // Arrange: 9 available, 6 consumers each asking for 3. Exactly 3 fit and fill the listing.
        Scenario scenario = arrange(9, 6, 3);

        // Act
        Outcome outcome = approveAllConcurrently(scenario);

        // Assert
        assertThat(outcome.unexpectedFailures()).isEmpty();
        assertThat(outcome.successes()).isEqualTo(3);
        assertThat(outcome.rejectedForQuantity()).isEqualTo(3);
        assertReservationConsistent(scenario, 9);

        FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
        assertThat(listing.getQuantityRemaining()).isZero();
        assertThat(listing.getStatus()).isEqualTo(ListingStatus.FULLY_RESERVED);
    }

    // ── Arrange / act helpers ────────────────────────────────────────────

    private Scenario arrange(int quantityAvailable, int consumerCount, int quantityPerRequest) {
        Organisation provider = saveApprovedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);

        FoodListing listing = new FoodListing(
                provider.getId(), "Concurrency test listing", null, FoodCategory.OTHER,
                quantityAvailable, "portions", null, null, null, null,
                Instant.now().plus(1, ChronoUnit.DAYS), "Testville", "South Africa",
                "1 Private Road", DeliveryArrangement.COLLECTION, null);
        listing.publish();
        listing = listingRepository.save(listing);
        listingIds.add(listing.getId());

        List<UUID> requestIds = new ArrayList<>();
        for (int i = 0; i < consumerCount; i++) {
            Organisation consumer = saveApprovedOrganisation("consumer-" + i, PlatformRole.SERVICE_CONSUMER);
            DonationRequest request = requestRepository.save(new DonationRequest(
                    listing.getId(), consumer.getId(), quantityPerRequest,
                    DeliveryArrangement.COLLECTION, null));
            requestIds.add(request.getId());
        }
        return new Scenario(provider, listing.getId(), requestIds, quantityAvailable);
    }

    private Organisation saveApprovedOrganisation(String label, PlatformRole role) {
        String email = EMAIL_PREFIX + label + "-" + UUID.randomUUID() + "@example.test";
        Organisation organisation = new Organisation(
                "Concurrency " + label, null, role, email, null, null, null, "Testville", "South Africa");
        organisation.transitionTo(OrganisationStatus.APPROVED);
        organisation = organisationRepository.save(organisation);
        organisationIds.add(organisation.getId());
        return organisation;
    }

    /** Releases all approval attempts at the same instant so they contend for the listing lock. */
    private Outcome approveAllConcurrently(Scenario scenario) throws Exception {
        int attempts = scenario.requestIds().size();
        ExecutorService executor = Executors.newFixedThreadPool(attempts);
        CountDownLatch ready = new CountDownLatch(attempts);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Throwable>> futures = new ArrayList<>();

        try {
            for (UUID requestId : scenario.requestIds()) {
                Callable<Throwable> attempt = () -> {
                    ready.countDown();
                    start.await();
                    try {
                        donationRequestService.approveRequest(requestId, scenario.provider());
                        return null;
                    } catch (Throwable t) {
                        return t;
                    }
                };
                futures.add(executor.submit(attempt));
            }
            assertThat(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            int successes = 0;
            int rejectedForQuantity = 0;
            List<Throwable> unexpected = new ArrayList<>();
            for (Future<Throwable> future : futures) {
                Throwable failure = getResult(future);
                if (failure == null) {
                    successes++;
                } else if (failure instanceof IllegalStateException
                        && failure.getMessage() != null
                        && failure.getMessage().startsWith("Insufficient quantity")) {
                    rejectedForQuantity++;
                } else {
                    unexpected.add(failure);
                }
            }
            return new Outcome(successes, rejectedForQuantity, unexpected);
        } finally {
            executor.shutdownNow();
        }
    }

    private Throwable getResult(Future<Throwable> future) throws InterruptedException, ExecutionException {
        try {
            return future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (java.util.concurrent.TimeoutException e) {
            return e;
        }
    }

    // ── Assertions ───────────────────────────────────────────────────────

    /**
     * Checks the persisted state, not just the thread results: the reserved total on the
     * listing equals the sum of approved request quantities and never exceeds what was available.
     */
    private void assertReservationConsistent(Scenario scenario, int expectedReserved) {
        FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
        List<DonationRequest> requests = requestRepository.findByListingIdOrderByCreatedAtDesc(scenario.listingId());

        int approvedTotal = requests.stream()
                .filter(r -> r.getStatus() == RequestStatus.APPROVED)
                .mapToInt(DonationRequest::getApprovedQuantity)
                .sum();
        long approvedCount = requests.stream().filter(r -> r.getStatus() == RequestStatus.APPROVED).count();
        long stillPending = requests.stream().filter(r -> r.getStatus() == RequestStatus.PENDING).count();
        Integer handoverCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM handovers WHERE listing_id = ?", Integer.class, scenario.listingId());

        assertThat(listing.getQuantityReserved()).isLessThanOrEqualTo(scenario.quantityAvailable());
        assertThat(approvedTotal).isLessThanOrEqualTo(scenario.quantityAvailable());
        assertThat(listing.getQuantityReserved()).isEqualTo(expectedReserved);
        assertThat(listing.getQuantityReserved()).isEqualTo(approvedTotal);
        // One handover per approved request, none for the requests that lost the race
        assertThat(handoverCount).isEqualTo((int) approvedCount);
        assertThat(approvedCount + stillPending).isEqualTo(scenario.requestIds().size());
    }

    private record Scenario(Organisation provider, UUID listingId, List<UUID> requestIds, int quantityAvailable) {}

    private record Outcome(int successes, int rejectedForQuantity, List<Throwable> unexpectedFailures) {}
}
