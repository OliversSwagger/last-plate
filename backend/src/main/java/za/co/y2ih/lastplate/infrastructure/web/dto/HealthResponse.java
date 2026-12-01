package za.co.y2ih.lastplate.infrastructure.web.dto;

import java.time.Instant;

/**
 * Response body for the platform health check endpoint.
 */
public record HealthResponse(
        String status,
        String application,
        String version,
        Instant timestamp
) {}
