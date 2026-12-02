package za.co.y2ih.lastplate.infrastructure.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import za.co.y2ih.lastplate.infrastructure.web.dto.ErrorResponse;
import za.co.y2ih.lastplate.infrastructure.geocoding.GeocodingUnavailableException;
import za.co.y2ih.lastplate.infrastructure.geocoding.RateLimitExceededException;
import za.co.y2ih.lastplate.modules.donation.domain.exception.DonationRequestNotFoundException;
import za.co.y2ih.lastplate.modules.donation.domain.exception.DuplicateRequestException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.FoodListingNotFoundException;
import za.co.y2ih.lastplate.modules.foodlisting.domain.exception.LocationNotConfirmedException;
import za.co.y2ih.lastplate.modules.handover.domain.exception.HandoverNotFoundException;
import za.co.y2ih.lastplate.modules.trustandsafety.domain.exception.ReportNotFoundException;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationAlreadyExistsException;
import za.co.y2ih.lastplate.modules.organisation.domain.exception.OrganisationNotFoundException;

import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(
            MethodArgumentNotValidException ex, WebRequest request) {
        String details = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .collect(Collectors.joining(", "));
        log.warn("Validation failed for {}: {}", request.getDescription(false), details);
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("VALIDATION_ERROR",
                        "Request validation failed: " + details,
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(ReportNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleReportNotFound(
            ReportNotFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("REPORT_NOT_FOUND", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(HandoverNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleHandoverNotFound(
            HandoverNotFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("HANDOVER_NOT_FOUND", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(DonationRequestNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleDonationRequestNotFound(
            DonationRequestNotFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("DONATION_REQUEST_NOT_FOUND", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(DuplicateRequestException.class)
    public ResponseEntity<ErrorResponse> handleDuplicateRequest(
            DuplicateRequestException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("DUPLICATE_REQUEST", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(FoodListingNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleFoodListingNotFound(
            FoodListingNotFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("FOOD_LISTING_NOT_FOUND", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(LocationNotConfirmedException.class)
    public ResponseEntity<ErrorResponse> handleLocationNotConfirmed(
            LocationNotConfirmedException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("LOCATION_NOT_CONFIRMED", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(RateLimitExceededException.class)
    public ResponseEntity<ErrorResponse> handleRateLimitExceeded(
            RateLimitExceededException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(new ErrorResponse("RATE_LIMITED", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(GeocodingUnavailableException.class)
    public ResponseEntity<ErrorResponse> handleGeocodingUnavailable(
            GeocodingUnavailableException ex, WebRequest request) {
        // The cause was already logged by the provider adapter; do not repeat the address or provider detail
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body(new ErrorResponse("GEOCODING_UNAVAILABLE",
                        "Address search is temporarily unavailable. You can still save the listing and confirm the location later.",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(OrganisationNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleOrganisationNotFound(
            OrganisationNotFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("ORGANISATION_NOT_FOUND", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(OrganisationAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleOrganisationAlreadyExists(
            OrganisationAlreadyExistsException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("ORGANISATION_ALREADY_EXISTS", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(
            MethodArgumentTypeMismatchException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("BAD_REQUEST", "Invalid value for parameter '" + ex.getName() + "'",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(
            HttpMessageNotReadableException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("BAD_REQUEST", "The request body is missing or malformed",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED)
                .body(new ErrorResponse("METHOD_NOT_ALLOWED", "This operation is not supported on this resource",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(
            NoResourceFoundException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(new ErrorResponse("NOT_FOUND", "The requested resource does not exist",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleIllegalArgument(
            IllegalArgumentException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(new ErrorResponse("BAD_REQUEST", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<ErrorResponse> handleIllegalState(
            IllegalStateException ex, WebRequest request) {
        log.warn("Invalid state transition: {}", ex.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorResponse("INVALID_STATE_TRANSITION", ex.getMessage(),
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(
            AccessDeniedException ex, WebRequest request) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorResponse("ACCESS_DENIED", "You do not have permission to perform this action.",
                        Instant.now(), request.getDescription(false)));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGeneric(Exception ex, WebRequest request) {
        log.error("Unhandled exception for {}: {}", request.getDescription(false), ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorResponse("INTERNAL_ERROR",
                        "An unexpected error occurred. Please try again later.",
                        Instant.now(), request.getDescription(false)));
    }
}
