package za.co.y2ih.lastplate.modules.reporting.infrastructure.web.dto;

import java.time.Instant;
import java.util.List;

/**
 * Platform totals derived from recorded activity only.
 * Quantities are grouped by the unit recorded on each listing and never added across units.
 * No meal estimates are produced.
 */
public record ImpactReportResponse(
        long totalListings,
        long totalRequests,
        long approvedRequests,
        long completedHandovers,
        long handoversWithDiscrepancy,
        long approvedServiceProviders,
        long approvedServiceConsumers,
        List<UnitQuantity> quantityReceivedByUnit,
        Instant generatedAt
) {
    public record UnitQuantity(String unit, long quantity) {}
}
