package za.co.y2ih.lastplate.modules.discovery.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Discovery settings ({@code discovery.*}). Radii are in kilometres.
 *
 * @param defaultRadiusKm radius used when a search gives an origin but no radius
 * @param maxRadiusKm     largest radius a search may ask for
 * @param maxPageSize     largest page size a search may ask for
 */
@ConfigurationProperties(prefix = "discovery")
public record DiscoveryProperties(
        @DefaultValue("25") int defaultRadiusKm,
        @DefaultValue("100") int maxRadiusKm,
        @DefaultValue("50") int maxPageSize) {
}
