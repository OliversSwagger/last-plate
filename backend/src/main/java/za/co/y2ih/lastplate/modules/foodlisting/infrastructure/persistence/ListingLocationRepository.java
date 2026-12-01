package za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

/**
 * Reads and writes the PostGIS {@code food_listings.location} column.
 *
 * <p>The column is intentionally not mapped on {@link FoodListing}: Hibernate Spatial maps JTS
 * types to {@code geometry} and cannot bind to a {@code geography} column. All access goes
 * through the native SQL below. SQL uses {@code CAST(... AS geography)} rather than the
 * {@code ::} operator so the named-parameter parser is never confused.</p>
 *
 * <p>There is deliberately no method that reads the coordinates back: they are private and no
 * API returns them. Discovery computes distances inside the database.</p>
 */
public interface ListingLocationRepository extends Repository<FoodListing, UUID> {

    /** Stores the confirmed position. Note {@code ST_MakePoint} takes longitude first. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE food_listings
            SET location = CAST(ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326) AS geography)
            WHERE id = :id
            """, nativeQuery = true)
    int setLocation(@Param("id") UUID id,
                    @Param("latitude") double latitude,
                    @Param("longitude") double longitude);

    /** Removes the stored position, for example when the address changed. */
    @Transactional
    @Modifying(flushAutomatically = true)
    @Query(value = "UPDATE food_listings SET location = NULL WHERE id = :id", nativeQuery = true)
    int clearLocation(@Param("id") UUID id);

    @Query(value = """
            SELECT EXISTS (SELECT 1 FROM food_listings WHERE id = :id AND location IS NOT NULL)
            """, nativeQuery = true)
    boolean hasLocation(@Param("id") UUID id);

    /** Returns the subset of the given listing ids that have a confirmed location. Callers must not pass an empty collection. */
    @Query(value = """
            SELECT id FROM food_listings WHERE id IN (:ids) AND location IS NOT NULL
            """, nativeQuery = true)
    List<UUID> findIdsWithLocation(@Param("ids") Collection<UUID> ids);
}
