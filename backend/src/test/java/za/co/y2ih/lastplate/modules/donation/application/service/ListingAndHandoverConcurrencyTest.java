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
import za.co.y2ih.lastplate.modules.foodlisting.application.service.FoodListingService;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.CreateFoodListingRequest;
import za.co.y2ih.lastplate.modules.handover.application.service.HandoverService;
import za.co.y2ih.lastplate.modules.handover.domain.model.Handover;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;
import za.co.y2ih.lastplate.modules.handover.infrastructure.persistence.HandoverRepository;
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
 * Concurrency checks for the remaining paths that change a listing's quantities or a request's
 * status: withdrawing a listing, editing a listing, and completing a handover, each racing the
 * operation it can conflict with. Real PostgreSQL on the {@code test} profile; skipped unless the
 * datasource URL contains "test". Each scenario repeats over fresh listings because a race is
 * probabilistic.
 */
@SpringBootTest
@ActiveProfiles("test")
class ListingAndHandoverConcurrencyTest {

    private static final String EMAIL_PREFIX = "listing-handover-concurrency-test-";
    private static final long TIMEOUT_SECONDS = 60;
    private static final int ROUNDS = 15;

    @Autowired private DonationRequestService donationRequestService;
    @Autowired private FoodListingService foodListingService;
    @Autowired private HandoverService handoverService;
    @Autowired private OrganisationRepository organisationRepository;
    @Autowired private FoodListingRepository listingRepository;
    @Autowired private DonationRequestRepository requestRepository;
    @Autowired private HandoverRepository handoverRepository;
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
    void shouldNeverLoseAReservationWhenListingIsWithdrawnWhileRequestIsApproved() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: 10 available, one pending request for 4
            Scenario s = arrange(10, 1, 4);
            Request request = s.requests().get(0);

            // Act
            List<Throwable> results = runTogether(List.of(
                    () -> attempt(() -> foodListingService.withdrawListing(s.listingId(), s.provider())),
                    () -> attempt(() -> donationRequestService.approveRequest(request.id(), s.provider()))));

            // Assert: exactly one wins. Either the listing is withdrawn with nothing reserved, or
            // the request is approved with 4 reserved and the listing still on offer.
            Throwable withdrawFailure = results.get(0);
            Throwable approveFailure = results.get(1);
            assertThat(withdrawFailure == null ^ approveFailure == null)
                    .as("round %d: exactly one of withdraw/approve must succeed (withdraw=%s, approve=%s)",
                            round, withdrawFailure, approveFailure)
                    .isTrue();

            FoodListing listing = listingRepository.findById(s.listingId()).orElseThrow();
            RequestStatus status = requestRepository.findById(request.id()).orElseThrow().getStatus();
            if (withdrawFailure == null) {
                assertThat(listing.getStatus()).as("round %d", round).isEqualTo(ListingStatus.WITHDRAWN);
                assertThat(listing.getQuantityReserved()).as("round %d", round).isZero();
                assertThat(status).as("round %d", round).isEqualTo(RequestStatus.PENDING);
            } else {
                assertThat(withdrawFailure).isInstanceOf(IllegalStateException.class);
                assertThat(listing.getStatus()).as("round %d", round).isEqualTo(ListingStatus.AVAILABLE);
                assertThat(listing.getQuantityReserved()).as("round %d reservation must survive", round).isEqualTo(4);
                assertThat(status).as("round %d", round).isEqualTo(RequestStatus.APPROVED);
            }
        }
    }

    @Test
    void shouldNeverDropTotalBelowReservedWhenListingIsEditedWhileRequestIsApproved() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: 10 available, one pending request for 6. Edit lowers the total to 5.
            Scenario s = arrange(10, 1, 6);
            Request request = s.requests().get(0);
            CreateFoodListingRequest edit = editRequest(5);

            // Act
            List<Throwable> results = runTogether(List.of(
                    () -> attempt(() -> foodListingService.updateListing(s.listingId(), s.provider(), edit)),
                    () -> attempt(() -> donationRequestService.approveRequest(request.id(), s.provider()))));

            // Assert: they cannot both succeed, and reserved never exceeds the available total
            Throwable editFailure = results.get(0);
            Throwable approveFailure = results.get(1);
            assertThat(editFailure == null && approveFailure == null)
                    .as("round %d: edit to 5 and approval of 6 must not both succeed", round).isFalse();
            assertThat(editFailure == null || editFailure instanceof IllegalStateException)
                    .as("round %d edit failure: %s", round, editFailure).isTrue();
            assertThat(approveFailure == null || approveFailure instanceof IllegalStateException)
                    .as("round %d approve failure: %s", round, approveFailure).isTrue();

            FoodListing listing = listingRepository.findById(s.listingId()).orElseThrow();
            RequestStatus status = requestRepository.findById(request.id()).orElseThrow().getStatus();
            assertThat(listing.getQuantityReserved()).as("round %d", round)
                    .isLessThanOrEqualTo(listing.getQuantityAvailable());
            if (status == RequestStatus.APPROVED) {
                assertThat(listing.getQuantityReserved()).as("round %d", round).isEqualTo(6);
                assertThat(listing.getQuantityAvailable()).as("round %d", round).isEqualTo(10);
            } else {
                assertThat(listing.getQuantityReserved()).as("round %d", round).isZero();
                assertThat(listing.getQuantityAvailable()).as("round %d", round).isEqualTo(5);
            }
        }
    }

    @Test
    void shouldEndConsistentWhenHandoverIsCompletedWhileRequestIsCancelled() throws Exception {
        for (int round = 1; round <= ROUNDS; round++) {
            // Arrange: approved request for 4 with a handover that the provider has confirmed
            Scenario s = arrange(10, 1, 4);
            Request request = s.requests().get(0);
            donationRequestService.approveRequest(request.id(), s.provider());
            Handover handover = handoverRepository.findByDonationRequestId(request.id()).orElseThrow();
            handoverService.confirmByProvider(handover.getId(), s.provider(), 4, null);

            // Act: consumer confirms receipt while the same consumer cancels the request
            List<Throwable> results = runTogether(List.of(
                    () -> attempt(() -> handoverService.confirmByConsumer(handover.getId(), request.consumer(), 4, null)),
                    () -> attempt(() -> donationRequestService.cancelRequest(request.id(), request.consumer(), "race"))));

            // Assert: exactly one wins, and the stored state agrees with the winner
            Throwable confirmFailure = results.get(0);
            Throwable cancelFailure = results.get(1);
            assertThat(confirmFailure == null ^ cancelFailure == null)
                    .as("round %d: exactly one of confirm/cancel must succeed (confirm=%s, cancel=%s)",
                            round, confirmFailure, cancelFailure)
                    .isTrue();

            FoodListing listing = listingRepository.findById(s.listingId()).orElseThrow();
            RequestStatus status = requestRepository.findById(request.id()).orElseThrow().getStatus();
            HandoverStatus handoverStatus = handoverRepository.findById(handover.getId()).orElseThrow().getStatus();
            if (confirmFailure == null) {
                assertThat(status).as("round %d", round).isEqualTo(RequestStatus.COMPLETED);
                assertThat(handoverStatus).as("round %d", round).isEqualTo(HandoverStatus.COMPLETED);
                assertThat(listing.getQuantityReserved()).as("round %d completed donation keeps its quantity", round)
                        .isEqualTo(4);
            } else {
                assertThat(status).as("round %d", round).isEqualTo(RequestStatus.CANCELLED);
                assertThat(handoverStatus).as("round %d cancelled request must not leave a completed handover", round)
                        .isNotEqualTo(HandoverStatus.COMPLETED);
                assertThat(listing.getQuantityReserved()).as("round %d cancelled request releases its quantity", round)
                        .isZero();
            }
        }
    }

    // ── Arrange / act helpers ────────────────────────────────────────────

    private CreateFoodListingRequest editRequest(int quantityAvailable) {
        CreateFoodListingRequest edit = new CreateFoodListingRequest();
        edit.setTitle("Edited concurrency test listing");
        edit.setCategory(FoodCategory.OTHER);
        edit.setQuantityAvailable(quantityAvailable);
        edit.setUnitOfMeasurement("portions");
        edit.setCollectionDeadline(Instant.now().plus(1, ChronoUnit.DAYS));
        edit.setLocationCity("Testville");
        edit.setExactAddress("1 Private Road");
        return edit;
    }

    private Scenario arrange(int quantityAvailable, int consumerCount, int quantityPerRequest) {
        Organisation provider = saveApprovedOrganisation("provider", PlatformRole.SERVICE_PROVIDER);

        FoodListing listing = new FoodListing(
                provider.getId(), "Listing and handover concurrency test", null, FoodCategory.OTHER,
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
                "Listing handover concurrency " + label, null, role, email, null, null, null,
                "Testville", "South Africa");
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

    private record Request(UUID id, Organisation consumer) {}

    private record Scenario(Organisation provider, UUID listingId, List<Request> requests) {}
}
