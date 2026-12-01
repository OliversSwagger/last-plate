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
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Checks that {@link DonationRequestService#cancelRequest} keeps the listing's reserved
 * quantity correct when it runs at the same time as other cancels or approvals.
 *
 * <p>A race is probabilistic, so each scenario repeats over several fresh listings. A failure
 * is proof of a defect; a pass on every round is strong evidence but not a proof.</p>
 *
 * <p>Runs against real PostgreSQL on the {@code test} profile and is skipped unless the
 * datasource URL contains "test". It removes the rows it creates.</p>
 */
@SpringBootTest
@ActiveProfiles("test")
class CancelRequestConcurrencyTest {

    private static final String EMAIL_PREFIX = "cancel-concurrency-test-";
    private static final long TIMEOUT_SECONDS = 60;
    private static final int ROUNDS = 15;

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
    void shouldReleaseAllQuantityWhenApprovedRequestsAreCancelledSimultaneously() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: 10 available, 4 approved requests of 2 each (8 reserved)
            Scenario scenario = arrange(10, 4, 2);
            for (Request r : scenario.requests()) {
                donationRequestService.approveRequest(r.id(), scenario.provider());
            }
            assertThat(reserved(scenario)).as("round %d precondition", round).isEqualTo(8);

            // Act: cancel all four at the same time
            List<Callable<Throwable>> attempts = new ArrayList<>();
            for (Request r : scenario.requests()) {
                attempts.add(() -> attempt(() ->
                        donationRequestService.cancelRequest(r.id(), r.consumer(), "concurrent cancel")));
            }
            List<Throwable> failures = runTogether(attempts);

            // Assert: no lost update, so everything is released
            assertThat(failures).as("round %d unexpected failures", round).containsOnly((Throwable) null);
            assertThat(requestStatuses(scenario)).as("round %d request statuses", round)
                    .containsOnly(RequestStatus.CANCELLED);
            FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
            assertThat(listing.getQuantityReserved())
                    .as("round %d reserved quantity after all approved requests were cancelled", round)
                    .isZero();
            assertThat(listing.getStatus()).as("round %d listing status", round).isEqualTo(ListingStatus.AVAILABLE);
        }
    }

    @Test
    void shouldKeepReservedQuantityConsistentWhenCancelRacesWithApproval() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: 10 available. Request A (6) is approved; request B (6) is pending and only
            // fits if A is cancelled first.
            Scenario scenario = arrange(10, 2, 6);
            Request requestA = scenario.requests().get(0);
            Request requestB = scenario.requests().get(1);
            donationRequestService.approveRequest(requestA.id(), scenario.provider());
            assertThat(reserved(scenario)).as("round %d precondition", round).isEqualTo(6);

            // Act: cancel A while approving B
            List<Throwable> failures = runTogether(List.of(
                    () -> attempt(() -> donationRequestService.cancelRequest(requestA.id(), requestA.consumer(), "race")),
                    () -> attempt(() -> donationRequestService.approveRequest(requestB.id(), scenario.provider()))));

            // Assert: cancel always succeeds; approve may only fail for lack of quantity
            assertThat(failures.get(0)).as("round %d cancel failure", round).isNull();
            Throwable approveFailure = failures.get(1);
            if (approveFailure != null) {
                assertThat(approveFailure).as("round %d approve failure", round).isInstanceOf(IllegalStateException.class);
                assertThat(approveFailure.getMessage()).startsWith("Insufficient quantity");
            }

            // The invariant that matters: reserved quantity equals what approved requests hold
            FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
            List<DonationRequest> requests = requestRepository.findByListingIdOrderByCreatedAtDesc(scenario.listingId());
            int approvedTotal = requests.stream()
                    .filter(r -> r.getStatus() == RequestStatus.APPROVED)
                    .mapToInt(DonationRequest::getApprovedQuantity)
                    .sum();
            assertThat(requestStatus(requests, requestA.id())).isEqualTo(RequestStatus.CANCELLED);
            assertThat(listing.getQuantityReserved())
                    .as("round %d reserved quantity must equal the total held by approved requests", round)
                    .isEqualTo(approvedTotal);
            assertThat(listing.getQuantityReserved()).isLessThanOrEqualTo(listing.getQuantityAvailable());
            assertThat(listing.getQuantityAvailable()).as("round %d available quantity unchanged", round).isEqualTo(10);
            assertThat(listing.getQuantityRemaining()).isEqualTo(listing.getQuantityAvailable() - approvedTotal);
        }
    }

    @Test
    void shouldReleaseQuantityOnlyOnceWhenSameRequestIsCancelledSimultaneously() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: 10 available. A (2) and B (2) are approved, so 4 are reserved.
            // B keeps 2 reserved, so a double release of A would show as reserved < 2.
            // (releaseQuantity clamps at zero, so a single-request scenario would hide the bug.)
            Scenario scenario = arrange(10, 2, 2);
            Request requestA = scenario.requests().get(0);
            Request requestB = scenario.requests().get(1);
            donationRequestService.approveRequest(requestA.id(), scenario.provider());
            donationRequestService.approveRequest(requestB.id(), scenario.provider());
            assertThat(reserved(scenario)).as("round %d precondition", round).isEqualTo(4);

            // Act: the same consumer cancels request A twice at the same moment
            List<Throwable> results = runTogether(List.of(
                    () -> attempt(() -> donationRequestService.cancelRequest(requestA.id(), requestA.consumer(), "first")),
                    () -> attempt(() -> donationRequestService.cancelRequest(requestA.id(), requestA.consumer(), "second"))));

            // Assert: exactly one cancel wins; the other is refused by the state rule
            long successes = results.stream().filter(r -> r == null).count();
            assertThat(successes).as("round %d successful cancellations of the same request", round).isEqualTo(1);
            for (Throwable failure : results) {
                if (failure != null) {
                    assertThat(failure).as("round %d losing cancel", round).isInstanceOf(IllegalStateException.class);
                }
            }

            // Quantity released exactly once: only B's 2 units remain reserved
            FoodListing listing = listingRepository.findById(scenario.listingId()).orElseThrow();
            List<DonationRequest> requests = requestRepository.findByListingIdOrderByCreatedAtDesc(scenario.listingId());
            assertThat(requestStatus(requests, requestA.id())).isEqualTo(RequestStatus.CANCELLED);
            assertThat(requestStatus(requests, requestB.id())).isEqualTo(RequestStatus.APPROVED);
            assertThat(listing.getQuantityReserved())
                    .as("round %d reserved quantity (A released once, B still holds 2)", round)
                    .isEqualTo(2);
            assertThat(listing.getQuantityAvailable()).as("round %d available quantity unchanged", round).isEqualTo(10);
            assertThat(listing.getQuantityRemaining()).as("round %d remaining quantity", round).isEqualTo(8);
        }
    }

    // ── Arrange / act helpers ────────────────────────────────────────────

    private Scenario arrange(int quantityAvailable, int consumerCount, int quantityPerRequest) {
        Organisation provider = saveApprovedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);

        FoodListing listing = new FoodListing(
                provider.getId(), "Cancel concurrency test listing", null, FoodCategory.OTHER,
                quantityAvailable, "portions", null, null, null, null,
                Instant.now().plus(1, ChronoUnit.DAYS), "Testville", "South Africa",
                "1 Private Road", DeliveryArrangement.COLLECTION, null);
        listing.publish();
        listing = listingRepository.save(listing);
        listingIds.add(listing.getId());

        List<Request> requests = new ArrayList<>();
        for (int i = 0; i < consumerCount; i++) {
            Organisation consumer = saveApprovedOrganisation("consumer-" + i, PlatformRole.SERVICE_CONSUMER);
            DonationRequest request = requestRepository.save(new DonationRequest(
                    listing.getId(), consumer.getId(), quantityPerRequest,
                    DeliveryArrangement.COLLECTION, null));
            requests.add(new Request(request.getId(), consumer));
        }
        return new Scenario(provider, listing.getId(), requests);
    }

    private Organisation saveApprovedOrganisation(String label, PlatformRole role) {
        String email = EMAIL_PREFIX + label + "-" + UUID.randomUUID() + "@example.test";
        Organisation organisation = new Organisation(
                "Cancel concurrency " + label, null, role, email, null, null, null, "Testville", "South Africa");
        organisation.transitionTo(OrganisationStatus.APPROVED);
        organisation = organisationRepository.save(organisation);
        organisationIds.add(organisation.getId());
        return organisation;
    }

    /** Runs the actions on separate threads, released together. Returns each outcome (null = success). */
    private List<Throwable> runTogether(List<Callable<Throwable>> actions) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(actions.size());
        CountDownLatch ready = new CountDownLatch(actions.size());
        CountDownLatch start = new CountDownLatch(1);
        List<Future<Throwable>> futures = new ArrayList<>();
        try {
            for (Callable<Throwable> action : actions) {
                futures.add(executor.submit(() -> {
                    ready.countDown();
                    start.await();
                    return action.call();
                }));
            }
            assertThat(ready.await(TIMEOUT_SECONDS, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            List<Throwable> results = new ArrayList<>();
            for (Future<Throwable> future : futures) {
                try {
                    results.add(future.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
                } catch (TimeoutException e) {
                    results.add(e);
                }
            }
            return results;
        } finally {
            executor.shutdownNow();
        }
    }

    private Throwable attempt(Runnable action) {
        try {
            action.run();
            return null;
        } catch (Throwable t) {
            return t;
        }
    }

    // ── Read helpers ─────────────────────────────────────────────────────

    private int reserved(Scenario scenario) {
        return listingRepository.findById(scenario.listingId()).orElseThrow().getQuantityReserved();
    }

    private List<RequestStatus> requestStatuses(Scenario scenario) {
        return requestRepository.findByListingIdOrderByCreatedAtDesc(scenario.listingId()).stream()
                .map(DonationRequest::getStatus)
                .toList();
    }

    private RequestStatus requestStatus(List<DonationRequest> requests, UUID id) {
        return requests.stream().filter(r -> r.getId().equals(id)).findFirst().orElseThrow().getStatus();
    }

    private record Request(UUID id, Organisation consumer) {}

    private record Scenario(Organisation provider, UUID listingId, List<Request> requests) {}
}
