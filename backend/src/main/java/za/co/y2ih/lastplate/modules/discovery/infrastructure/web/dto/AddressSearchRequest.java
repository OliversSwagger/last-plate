package za.co.y2ih.lastplate.modules.discovery.infrastructure.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodePurpose;

public record AddressSearchRequest(
        @NotBlank(message = "Address is required")
        @Size(max = 200, message = "Address must not exceed 200 characters")
        String query,

        @NotNull(message = "Purpose is required")
        GeocodePurpose purpose) {
}
