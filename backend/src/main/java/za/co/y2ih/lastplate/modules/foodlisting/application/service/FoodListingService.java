package za.co.y2ih.lastplate.modules.foodlisting.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.FoodListingNotFoundException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.LocationNotConfirmedException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.DeliveryArrangement;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodCategory;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.FoodListing;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.GeoCoordinates;
import za.co.y2ih.lastplate.modules.foodlisting.domain.model.ListingStatus;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.FoodListingRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.persistence.ListingLocationRepository;
import za.co.y2ih.lastplate.modules.foodlisting.infrastructure.web.dto.CreateFoodListingRequest;
import za.co.y2ih.lastplate.modules.organisation.domain.model.Organisation;
import za.co.y2ih.lastplate.modules.organisation.domain.model.OrganisationStatus;
import za.co.y2ih.lastplate.modules.organisation.domain.model.PlatformRole;

import java.time.Instant;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class FoodListingService {

    private static final Logger log = LoggerFactory.getLogger(FoodListingService.class);

    private final FoodListingRepository repository;
    private final ListingLocationRepository locationRepository;

    public FoodListingService(FoodListingRepository repository,
                              ListingLocationRepository locationRepository) {
        this.repository = repository;
        this.locationRepository = locationRepository;
    }

    @Transactional
    public FoodListing createListing(Organisation organisation, CreateFoodListingRequest request) {
        requireApprovedServiceProvider(organisation);

        // Validate the confirmed position before anything is written
        Optional<GeoCoordinates> coordinates =
                GeoCoordinates.ofNullable(request.getLatitude(), request.getLongitude());

        DeliveryArrangement arrangement = request.getDeliveryArrangement() != null
                ? request.getDeliveryArrangement()
                : DeliveryArrangement.COLLECTION;

        if (arrangement == DeliveryArrangement.PAID_DELIVERY && request.getDeliveryFeeRands() == null) {
            throw new IllegalArgumentException("Delivery fee is required for PAID_DELIVERY arrangement");
        }

        FoodListing listing = new FoodListing(
                organisation.getId(),
                request.getTitle(),
                request.getDescription(),
                request.getCategory(),
                request.getQuantityAvailable(),
                request.getUnitOfMeasurement(),
                request.getPreparationDate(),
                request.getUseByDate(),
                request.getStorageRequirements(),
                request.getAllergens(),
                request.getCollectionDeadline(),
                request.getLocationCity(),
                request.getLocationCountry() != null ? request.getLocationCountry() : "South Africa",
                request.getExactAddress(),
                arrangement,
                request.getDeliveryFeeRands()
        );

        // Flush so the row exists before the native location update below
        repository.saveAndFlush(listing);
        coordinates.ifPresent(c -> locationRepository.setLocation(
                listing.getId(), c.latitude(), c.longitude()));
        log.info("Food listing {} created by organisation {} (location confirmed: {})",
                listing.getId(), organisation.getId(), coordinates.isPresent());
        return listing;
    }

    @Transactional
    public FoodListing publishListing(UUID listingId, Organisation organisation) {
        requireApprovedServiceProvider(organisation);
        FoodListing listing = getOwnedListing(listingId, organisation.getId());
        // Status rule first, so a non-DRAFT listing reports the state problem
        listing.publish();
        if (!locationRepository.hasLocation(listingId)) {
            // Throwing rolls back the in-memory status change above
            throw new LocationNotConfirmedException(listingId);
        }
        log.info("Food listing {} published by organisation {}", listingId, organisation.getId());
        return listing;
    }

    @Transactional
    public FoodListing withdrawListing(UUID listingId, Organisation organisation) {
        requireApprovedServiceProvider(organisation);
        FoodListing listing = getOwnedListingForUpdate(listingId, organisation.getId());
        listing.withdraw();
        log.info("Food listing {} withdrawn by organisation {}", listingId, organisation.getId());
        return listing;
    }

    @Transactional
    public FoodListing updateListing(UUID listingId, Organisation organisation, CreateFoodListingRequest request) {
        requireApprovedServiceProvider(organisation);
        FoodListing listing = getOwnedListingForUpdate(listingId, organisation.getId());

        Optional<GeoCoordinates> coordinates =
                GeoCoordinates.ofNullable(request.getLatitude(), request.getLongitude());
        boolean addressChanged = !Objects.equals(
                normalise(listing.getExactAddress()), normalise(request.getExactAddress()));

        DeliveryArrangement arrangement = request.getDeliveryArrangement() != null
                ? request.getDeliveryArrangement()
                : listing.getDeliveryArrangement();

        listing.updateDetails(
                request.getTitle(), request.getDescription(), request.getCategory(),
                request.getQuantityAvailable(), request.getUnitOfMeasurement(),
                request.getPreparationDate(), request.getUseByDate(),
                request.getStorageRequirements(), request.getAllergens(),
                request.getCollectionDeadline(), request.getLocationCity(),
                request.getLocationCountry() != null ? request.getLocationCountry() : listing.getLocationCountry(),
                request.getExactAddress(), arrangement, request.getDeliveryFeeRands()
        );

        if (coordinates.isPresent()) {
            locationRepository.setLocation(listingId, coordinates.get().latitude(), coordinates.get().longitude());
        } else if (addressChanged) {
            // A position confirmed for the old address must not stay attached to a different address
            locationRepository.clearLocation(listingId);
            log.info("Food listing {} address changed without new coordinates; location cleared", listingId);
        }
        return listing;
    }

    /** Whether a collection location has been confirmed for the listing. Used for the owner's views only. */
    @Transactional(readOnly = true)
    public boolean isLocationConfirmed(UUID listingId) {
        return locationRepository.hasLocation(listingId);
    }

    /** Ids (from the given listings) that have a confirmed location. Used for the owner's dashboard. */
    @Transactional(readOnly = true)
    public Set<UUID> findLocationConfirmedIds(Collection<FoodListing> listings) {
        List<UUID> ids = listings.stream().map(FoodListing::getId).toList();
        if (ids.isEmpty()) {
            return Set.of();
        }
        return new HashSet<>(locationRepository.findIdsWithLocation(ids));
    }

    @Transactional(readOnly = true)
    public List<FoodListing> getMyListings(Organisation organisation) {
        return repository.findByOrganisationIdOrderByCreatedAtDesc(organisation.getId());
    }

    @Transactional(readOnly = true)
    public FoodListing getListingById(UUID id) {
        return repository.findById(id)
                .orElseThrow(() -> new FoodListingNotFoundException(id));
    }

    @Transactional(readOnly = true)
    public Page<FoodListing> getAvailableListings(FoodCategory category, Pageable pageable) {
        Instant now = Instant.now();
        if (category == null) {
            return repository.findByStatusAndCollectionDeadlineAfter(
                    ListingStatus.AVAILABLE, now, pageable);
        }
        return repository.findByStatusAndCategoryAndCollectionDeadlineAfter(
                ListingStatus.AVAILABLE, category, now, pageable);
    }

    // ── Helpers ──────────────────────────────────────────────────────────

    private void requireApprovedServiceProvider(Organisation organisation) {
        if (organisation.getPlatformRole() != PlatformRole.SERVICE_PROVIDER) {
            throw new AccessDeniedException("Only Service Provider organisations can manage food listings");
        }
        if (organisation.getStatus() != OrganisationStatus.APPROVED) {
            throw new AccessDeniedException("Organisation must be approved to manage food listings");
        }
    }

    private static String normalise(String address) {
        return address == null ? "" : address.trim();
    }

    private FoodListing getOwnedListingForUpdate(UUID listingId, UUID organisationId) {
        return repository.findByIdAndOrganisationIdForUpdate(listingId, organisationId)
                .orElseThrow(() -> new FoodListingNotFoundException(listingId));
    }

    private FoodListing getOwnedListing(UUID listingId, UUID organisationId) {
        return repository.findByIdAndOrganisationId(listingId, organisationId)
                .orElseThrow(() -> new FoodListingNotFoundException(listingId));
    }
}
