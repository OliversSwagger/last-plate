package za.co.y2ih.lastplate.modules.handover.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.y2ih.lastplate.modules.handover.domain.model.Handover;
import za.co.y2ih.lastplate.modules.handover.domain.model.HandoverStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface HandoverRepository extends JpaRepository<Handover, UUID> {

    Optional<Handover> findByDonationRequestId(UUID donationRequestId);

    /** Reads only the listing id, so the listing can be locked before the handover is loaded. */
    @Query("SELECT h.listingId FROM Handover h WHERE h.id = :handoverId")
    Optional<UUID> findListingIdByHandoverId(@Param("handoverId") UUID handoverId);

    List<Handover> findByProviderOrganisationIdOrderByCreatedAtDesc(UUID providerOrganisationId);

    List<Handover> findByConsumerOrganisationIdOrderByCreatedAtDesc(UUID consumerOrganisationId);

    List<Handover> findByStatusOrderByCreatedAtDesc(HandoverStatus status);

    long countByStatusIn(Collection<HandoverStatus> statuses);

    /** Quantity confirmed as received, grouped by the unit recorded on the listing. */
    @Query("""
            SELECT l.unitOfMeasurement, SUM(h.actualQuantityReceived)
            FROM Handover h, FoodListing l
            WHERE h.listingId = l.id AND h.status IN :statuses
            GROUP BY l.unitOfMeasurement
            ORDER BY l.unitOfMeasurement
            """)
    List<Object[]> sumReceivedByUnit(@Param("statuses") Collection<HandoverStatus> statuses);
}
