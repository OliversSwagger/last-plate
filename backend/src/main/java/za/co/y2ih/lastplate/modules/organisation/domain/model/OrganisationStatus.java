package za.co.y2ih.lastplate.modules.organisation.domain.model;

/**
 * Lifecycle status of an organisation on the Last Plate platform.
 */
public enum OrganisationStatus {
    PENDING_VERIFICATION,
    PENDING_REVIEW,
    APPROVED,
    MORE_INFO_REQUIRED,
    REJECTED,
    SUSPENDED
}
