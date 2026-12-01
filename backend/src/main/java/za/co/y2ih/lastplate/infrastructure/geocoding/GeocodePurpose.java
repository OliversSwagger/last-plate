package za.co.y2ih.lastplate.infrastructure.geocoding;

/**
 * Why an address is being geocoded. The purpose decides how the provider may use the result.
 */
public enum GeocodePurpose {

    /** A provider confirms the collection point of a listing. The position is stored, so the provider's storage terms apply. */
    LISTING_LOCATION,

    /** A consumer picks a search origin. The position is used once and never stored. */
    SEARCH_ORIGIN
}
