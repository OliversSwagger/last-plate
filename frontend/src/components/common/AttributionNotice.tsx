/** Where Amazon Location Service publishes its data sources and attribution. */
export const LOCATION_ATTRIBUTION_URL =
  "https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html";

/**
 * Notice required when Amazon Location data is used: users must be told about the data sources
 * with a link to the AWS attribution page. Shown wherever addresses are searched.
 */
export function AttributionNotice() {
  return (
    <p className="text-xs text-gray-500">
      Address search uses Amazon Location Service.{" "}
      <a
        href={LOCATION_ATTRIBUTION_URL}
        target="_blank"
        rel="noopener noreferrer"
        className="underline hover:text-gray-700"
      >
        Data sources and attribution
      </a>
    </p>
  );
}
