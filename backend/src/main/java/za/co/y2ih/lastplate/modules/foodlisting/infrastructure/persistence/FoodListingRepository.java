package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Listing persistence. Browsing and searching available food is done by the discovery module
 * ({@code DiscoverySearchRepository}); this repository only serves a provider's own listings.
 */
public interface FoodListingRepository extends JpaRepository<FoodListing, UUID> {

    List<FoodListing> findByOrganisationIdOrderByCreatedAtDesc(UUID organisationId);

    Optional<FoodListing> findByIdAndOrganisationId(UUID id, UUID organisationId);

    /**
     * Same lookup as {@link #findByIdAndOrganisationId} but takes the row lock used by approval,
     * rejection and cancellation. Withdrawing or editing a listing changes the same row, so it must
     * wait for any in-flight reservation instead of overwriting it with stale quantities.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM FoodListing f WHERE f.id = :id AND f.organisationId = :organisationId")
    Optional<FoodListing> findByIdAndOrganisationIdForUpdate(
            @Param("id") UUID id, @Param("organisationId") UUID organisationId);
}
