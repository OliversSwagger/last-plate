package za.co.y2ih.lastplate.modules.foodlisting.domain.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FoodListingQuantityTest {

    private FoodListing listing;

    @BeforeEach
    void setUp() {
        listing = new FoodListing(UUID.randomUUID(), "Bread", null, FoodCategory.BAKERY, 10, "loaves",
                null, null, null, null, Instant.now().plus(1, ChronoUnit.DAYS),
                "Cape Town", "South Africa", "1 Main St", DeliveryArrangement.COLLECTION, null);
        listing.publish();
    }

    @Test
    void shouldRejectEditThatLowersTotalBelowReservedQuantity() {
        listing.reserveQuantity(6);

        assertThatThrownBy(() -> edit(5))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already reserved");
        assertThat(listing.getQuantityAvailable()).isEqualTo(10);
    }

    @Test
    void shouldAllowEditThatKeepsTotalAtOrAboveReservedQuantity() {
        listing.reserveQuantity(6);

        edit(6);

        assertThat(listing.getQuantityAvailable()).isEqualTo(6);
        assertThat(listing.getQuantityReserved()).isEqualTo(6);
        assertThat(listing.getStatus()).isEqualTo(ListingStatus.FULLY_RESERVED);
    }

    @Test
    void shouldReopenFullyReservedListingWhenTotalIsRaised() {
        listing.reserveQuantity(10);
        assertThat(listing.getStatus()).isEqualTo(ListingStatus.FULLY_RESERVED);

        edit(15);

        assertThat(listing.getQuantityRemaining()).isEqualTo(5);
        assertThat(listing.getStatus()).isEqualTo(ListingStatus.AVAILABLE);
    }

    private void edit(int quantityAvailable) {
        listing.updateDetails("Bread", null, FoodCategory.BAKERY, quantityAvailable, "loaves",
                null, null, null, null, Instant.now().plus(1, ChronoUnit.DAYS),
                "Cape Town", "South Africa", "1 Main St", DeliveryArrangement.COLLECTION, null);
    }
}
