package za.co.y2ih.lastplate.modules.foodlisting.domain.model;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeoCoordinatesTest {

    @Test
    void shouldAcceptPositionInsideSouthAfrica() {
        GeoCoordinates cape = new GeoCoordinates(-33.9249, 18.4241);

        assertThat(cape.latitude()).isEqualTo(-33.9249);
        assertThat(cape.longitude()).isEqualTo(18.4241);
    }

    @Test
    void shouldReturnEmptyWhenNeitherValueIsSupplied() {
        assertThat(GeoCoordinates.ofNullable(null, null)).isEmpty();
    }

    @Test
    void shouldRejectLatitudeWithoutLongitudeAndTheReverse() {
        assertThatThrownBy(() -> GeoCoordinates.ofNullable(-33.9, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("together");
        assertThatThrownBy(() -> GeoCoordinates.ofNullable(null, 18.4))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("together");
    }

    @Test
    void shouldRejectValuesOutsideTheGlobe() {
        assertThatThrownBy(() -> new GeoCoordinates(91.0, 18.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GeoCoordinates(-33.0, 181.0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectPositionOutsideSouthAfrica() {
        // London
        assertThatThrownBy(() -> new GeoCoordinates(51.5072, -0.1276))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("South Africa");
        // Latitude and longitude swapped by mistake (Cape Town)
        assertThatThrownBy(() -> new GeoCoordinates(18.4241, -33.9249))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldRejectNaNAndInfinity() {
        assertThatThrownBy(() -> new GeoCoordinates(Double.NaN, 18.0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new GeoCoordinates(-33.0, Double.POSITIVE_INFINITY))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
