package za.co.y2ih.lastplate.modules.foodlisting.domain.exception;

import java.util.UUID;

public class FoodListingNotFoundException extends RuntimeException {
    public FoodListingNotFoundException(UUID id) {
        super("Food listing not found: " + id);
    }
}
