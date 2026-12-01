package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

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

    // Two explicit methods instead of "(:category IS NULL OR f.category = :category)".
    // A nullable enum parameter cannot be typed reliably against a PostgreSQL native enum column.
    Page<FoodListing> findByStatusAndCollectionDeadlineAfter(
            ListingStatus status, Instant now, Pageable pageable);

    Page<FoodListing> findByStatusAndCategoryAndCollectionDeadlineAfter(
            ListingStatus status, FoodCategory category, Instant now, Pageable pageable);
}
