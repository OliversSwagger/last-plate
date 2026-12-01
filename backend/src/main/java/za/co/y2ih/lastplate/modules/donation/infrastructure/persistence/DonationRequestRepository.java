package za.co.y2ih.lastplate.modules.donation.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.y2ih.lastplate.modules.donation.domain.model.DonationRequest;
import za.co.y2ih.lastplate.modules.donation.domain.model.RequestStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface DonationRequestRepository extends JpaRepository<DonationRequest, UUID> {

    List<DonationRequest> findByConsumerOrganisationIdOrderByCreatedAtDesc(UUID consumerOrganisationId);

    List<DonationRequest> findByListingIdOrderByCreatedAtDesc(UUID listingId);

    long countByStatusIn(java.util.Collection<RequestStatus> statuses);

    boolean existsByListingIdAndConsumerOrganisationIdAndStatusIn(
            UUID listingId, UUID consumerOrganisationId, List<RequestStatus> statuses);

    /**
     * Reads only the listing id of a request, without loading the request entity into the
     * persistence context. Used to take the listing lock before the request is read.
     */
    @Query("SELECT r.listingId FROM DonationRequest r WHERE r.id = :requestId")
    Optional<UUID> findListingIdByRequestId(@Param("requestId") UUID requestId);

    /**
     * Locks the food listing row for update during approval, rejection and cancellation.
     * Serialises every change to a listing's reserved quantity.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FoodListing f WHERE f.id = :listingId")
    Optional<za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing>
        findListingForUpdate(@Param("listingId") UUID listingId);
}
