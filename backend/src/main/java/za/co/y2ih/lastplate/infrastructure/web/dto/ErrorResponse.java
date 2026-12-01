package za.co.y2ih.lastplate.infrastructure.web.dto;

import java.time.Instant;

/**
 * Standard error response body returned for all API errors.
 *
 * <p>errorCode is a stable machine-readable identifier.
 * message is a human-readable description safe for the client.
 * Internal details such as stack traces must never appear here.</p>
 */
public record ErrorResponse(
        String errorCode,
        String message,
        Instant timestamp,
        String path
) {}
