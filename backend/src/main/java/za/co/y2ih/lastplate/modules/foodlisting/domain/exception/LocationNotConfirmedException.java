package za.co.y2ih.lastplate.modules.foodlisting.domain.exception;

import java.util.UUID;

/** Raised when a listing is published before its collection location has been confirmed. */
public class LocationNotConfirmedException extends RuntimeException {

    public LocationNotConfirmedException(UUID listingId) {
        super("Confirm the collection location before publishing this listing: " + listingId);
    }
}
