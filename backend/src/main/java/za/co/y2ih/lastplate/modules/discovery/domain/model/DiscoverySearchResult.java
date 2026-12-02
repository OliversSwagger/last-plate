package za.co.y2ih.lastplate.modules.discovery.domain.model;

import java.util.List;

/** One page of rows plus the total number of matching listings. */
public record DiscoverySearchResult(List<DiscoveryRow> rows, long totalElements) {
}
