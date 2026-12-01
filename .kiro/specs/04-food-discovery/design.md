# Specification 04 – Food Discovery
## design.md

**Status:** APPROVED with the Product Owner decisions in `requirements.md` §6 (D1–D13). Implementation has NOT started and is blocked until `tasks.md` is approved.
**Requirements:** `requirements.md` (same folder)
**Test plan:** `test-plan.md` (same folder)

The design follows the approved SAD (modular monolith, PostgreSQL + PostGIS, AWS-managed services, backend owns business rules). It introduces one new infrastructure package, one new Flyway migration and one new dependency, each listed for approval.

---

## 1. Research findings (confirmed before design)

All facts below come from the AWS documentation unless marked otherwise. Where I could not confirm something I say so.

### 1.1 Exact SDK dependency
- Artifact: `software.amazon.awssdk:geoplaces` (AWS SDK for Java v2, service "Geo Places", Amazon Location Places V2).
- Client class: `software.amazon.awssdk.services.geoplaces.GeoPlacesClient`, operation `geocode(GeocodeRequest)`.
- It is versioned by the AWS SDK BOM `software.amazon.awssdk:bom`, so `geoplaces` takes no separate version.
- **BOM verification (1 December 2026):** `backend/pom.xml` currently pins no AWS SDK BOM and has no `software.amazon.awssdk` dependency, because the SES adapter has not been built. So there is no "already pinned" version to verify against. I checked Maven Central: the latest BOM, `software.amazon.awssdk:bom:2.59.15`, manages both `geoplaces` and `sesv2`. The Product Owner's condition is: approve the dependency only after verifying that the exact pinned BOM version contains it, and do not change the BOM version without approval. Task T-01 therefore asks for approval of one BOM version, to be pinned once and shared by SES and Geo Places. Nothing is edited until then.
- It brings the SDK core transitive dependencies (auth, regions, HTTP client, JSON protocol), the same set `sesv2` brings. Once SES is added, `geoplaces` adds only its own small service jar.
- **Status: conditionally approved** (see the condition above). The SES approval does not cover it.
- Alternatives considered:
  - Call the REST API with Spring `RestClient` and an API key (`?key=`): no new dependency, but it relies on a long-lived secret, which conflicts with the IAM decision.
  - Call the REST API with SigV4 signing by hand: needs the SDK auth module anyway, so it saves nothing.
  - Recommendation: add `geoplaces` behind the interface.

### 1.2 API behaviour (`Geocode`, operation of `geo-places`)
- Request: `QueryText` (free text, 1..200 chars) or structured `QueryComponents`; optional `Filter.IncludeCountries` (alpha-2 or alpha-3, so `ZA` works), `Filter.IncludePlaceTypes`, `BiasPosition` ([lon, lat]), `MaxResults` (1..100, default 20), `Language`, `IntendedUse` (`SingleUse` default, or `Storage`).
- Response: `ResultItems` (0..100). Each item has `Position` as **[longitude, latitude]** (note the order), `Title`, `PlaceType` (for example `PointAddress`, `InterpolatedAddress`, `Street`, `PostalCode`, `Locality`), `Address` (label, locality, postal code, country), and `MatchScores.Overall` (0.0..1.0). The pricing bucket is returned in the `x-amz-geo-pricing-bucket` header.
- Errors: 400 ValidationException, 403 AccessDeniedException, 429 ThrottlingException, 500 InternalServerException. An empty `ResultItems` is a normal "no match" outcome.
- Storing results (even caching) requires `IntendedUse=Storage`, billed at the higher Stored price. Using `SingleUse` and storing the result violates the terms.
- IAM action: `geo-places:Geocode`. Resource type: provider, ARN `arn:aws:geo-places:<region>::provider/default`. No condition keys.
- Region: Europe (Ireland) `eu-west-1` is a supported region (endpoint `places.geo.eu-west-1.api.aws`). The SDK resolves the endpoint from the region.

### 1.3 South African address coverage
- South Africa (ZAF) is rated "Comprehensive" in every column of the AWS Amazon Location data-quality tables I could read (routing, place addresses, points of interest and address validation). I did not confirm which data provider supplies the Geocode API results.
- "Comprehensive" is a country-level rating. It does not guarantee a point-level match for informal settlements, farms or new developments. For that reason the design shows candidates to the user, flags low-confidence matches and never saves anything unconfirmed.
- I have not tested real South African addresses against the API. The manual smoke test (test plan §7) must use several real addresses, including a rural or informal one, and the Product Owner confirms the result.

### 1.4 Pricing and storage implications
- Places pricing is per request. Buckets: Label, Core, Advanced, Stored. A call with `IntendedUse=Storage` is charged at the **Stored** price, which is the highest bucket and caps the price of any single call.
- **Outstanding cost item:** the exact Stored rate has not been verified. The pricing page loads its tables with scripts and the text I could fetch did not include them, so I quote no number. **No free-tier allowance is assumed to cover Stored requests**, including any allowance AWS lists for the Core bucket. Until the rate is verified from https://aws.amazon.com/location/pricing/ or the AWS Pricing Calculator, treat every `LISTING_LOCATION` geocode call as billable at the Stored rate.
- Account credits (from the pricing page): new AWS accounts created from 15 July 2025 get up to USD 200 in Free Tier credits that can apply to eligible services including Amazon Location Service. That is account-level credit, not a Places request allowance. Whether this project's account qualifies, and whether credits cover Stored requests, are Product Owner checks. They are not assumed.
- Cost model for this design: one provider call per "Find address" click by a provider (Storage) or consumer (SingleUse). Expected calls per month = (listing creations + address edits) × average attempts per listing, plus consumer origin lookups. There is no call in discovery searches, publishing or browsing. For an MVP and demo this is in the hundreds, so spend is expected to be small. A monthly AWS Budget alert is part of the release plan.
- Database storage: one geography point per listing (about 32 bytes) plus a GiST index entry. Negligible. Only latitude and longitude are persisted; label, place id and score are not.
- Terms (read 1 December 2026): the AWS "Terms of use and data attribution" page says that when you use Amazon Location data you must give end users notice, in a reasonably conspicuous manner (for example in the end-user terms), with a link to https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html. It also refers to Section 82 of the AWS Service Terms. The page names HERE, Esri, GrabMaps and AWS/Overture as data sources. I did not confirm which provider supplies a given Geocode result. **Design response:** a short attribution notice with that link appears in the listing address form and the consumer search-origin picker, in the README, and in user-facing help or terms text. It is a release checklist item (FR-04-11, tasks R-1 and R-2). The MVP renders no AWS map, so no map attribution control is needed.

### 1.5 Hibernate and geography
`hibernate-spatial` maps JTS types to `geometry`. It cannot bind a parameter to a `geography` column without a cast, and the Product Owner asked for `geography`. The coordinate column is therefore not mapped on the `FoodListing` entity. It is written and read with explicit native SQL in a small repository. `ddl-auto: validate` ignores database columns that the entity does not map, so validation still passes.

---

## 2. Affected modules

| Module / package | Change |
|---|---|
| `db/migration` | New `V008__listing_location.sql` |
| `modules/foodlisting` | Listing create/update accept confirmed coordinates; publish requires coordinates; new `ListingLocationRepository` (native SQL) |
| `modules/discovery` | New application service, controller and `DiscoverySearchRepository`. The module is currently an empty folder. |
| `infrastructure/geocoding` (new) | `GeocodingProvider` port, Amazon adapter, disabled adapter, rate limiter |
| `infrastructure/configuration` | Properties classes for `geocoding.*` and `discovery.*` |
| `frontend/features/discovery`, `frontend/features/donations` or the listing feature | Browse page, listing form (address confirmation) |

No change to the donation, handover, notification or reporting modules.

---

## 3. Data model and migration plan

### 3.1 Migration `V008__listing_location.sql`
```sql
-- Last Plate – V008 Listing location (Spec 04)
-- PostGIS must already be installed. This statement does nothing when it is.
CREATE EXTENSION IF NOT EXISTS postgis;

ALTER TABLE food_listings
    ADD COLUMN location geography(Point, 4326);

CREATE INDEX idx_food_listings_location
    ON food_listings USING GIST (location);

COMMENT ON COLUMN food_listings.location IS
    'Confirmed exact collection position (lon/lat, WGS 84). NULL until a user confirms a geocoded address. Private: never returned by public APIs.';
```
- Nullable. Existing rows are untouched. No default and no backfill.
- No new enum and no change to existing columns.
- `CREATE EXTENSION IF NOT EXISTS postgis` is a no-op when the extension exists. On RDS the extension must be created once by a user with `rds_superuser`. If the application user lacks the right and the extension is missing, the migration fails at once, which is the intended fail-fast behaviour (as V001 already assumes).

### 3.2 Order of rollout
1. Confirm PostGIS exists on each database (`SELECT PostGIS_Version();`).
2. Back up `lastplate_dev` (pg_dump) before the first start with V008.
3. Start the backend. Flyway applies V008 on `lastplate_test` (when tests run) and `lastplate_dev`.
4. Verify: `\d food_listings` shows `location geography(Point,4326)` and the GiST index; `SELECT count(*) FROM food_listings WHERE location IS NOT NULL;` returns 0.
5. Production: same steps during Spec 08 deployment, after the RDS PostGIS check.

### 3.3 Rollback (manual, not run by Flyway)
Flyway never edits an applied migration. If the change must be undone before any coordinate is saved:
```sql
DROP INDEX IF EXISTS idx_food_listings_location;
ALTER TABLE food_listings DROP COLUMN IF EXISTS location;
DELETE FROM flyway_schema_history WHERE version = '008';
```
Once real coordinates exist, rollback loses them, so take a backup first.

### 3.4 Validation and constraints
- A `CHECK` on the bounding box is not added to the column. Validation happens in the service so error messages are useful, and the database stays free to hold non-South-African points if the scope widens.

---

## 4. Geocoding design

### 4.1 Port (application-facing, no AWS types)
```java
public interface GeocodingProvider {
    List<GeocodeCandidate> geocode(String addressText, GeocodePurpose purpose);
}
public enum GeocodePurpose { LISTING_LOCATION, SEARCH_ORIGIN }
public record GeocodeCandidate(String label, double latitude, double longitude,
                               Double matchScore, String placeType,
                               String locality, String postalCode) {}
```
Exceptions: `GeocodingUnavailableException` (outage, throttling, access denied, timeout) and `InvalidGeocodeQueryException`.

### 4.2 Adapters (package `infrastructure.geocoding`)
- `AmazonLocationGeocodingProvider`: holds a `GeoPlacesClient` built for the configured region. Per call: `QueryText` = trimmed input (reject blank or over 200 chars before calling), `Filter.IncludeCountries=["ZA"]`, `MaxResults=5`, `Language="en"`, `IntendedUse = Storage` for `LISTING_LOCATION` and `SingleUse` for `SEARCH_ORIGIN`. Maps `Position[0]` to longitude and `Position[1]` to latitude. Throttling, 5xx, access denied and timeouts become `GeocodingUnavailableException`. The raw AWS message is logged at ERROR without the query text.
- `DisabledGeocodingProvider`: used when `geocoding.provider=disabled`. It always throws `GeocodingUnavailableException`. It is the default for the `local` and `test` profiles, so no AWS call or credentials are needed to build or test.
- Selection: `geocoding.provider` = `amazon-location` (production) or `disabled`. Region `geocoding.aws.region` defaults to `eu-west-1`. Timeouts: API call 5 s, attempt 2 s, retries 2.
- Credentials: default AWS provider chain only (App Runner instance role in production, developer profile locally). No access keys in configuration.

### 4.3 Low-confidence flag
`lowConfidence = (matchScore != null && matchScore < 0.80) || placeType not in {PointAddress, InterpolatedAddress, SecondaryAddress}`. The threshold is a configuration value (`geocoding.low-confidence-threshold`). The flag only drives a UI warning.

### 4.4 Rate limit
`GeocodeRateLimiter`: in-memory sliding window per user id, 20 requests per 60 s (configurable). Exceeding it returns 429 `RATE_LIMITED`. Approved for the single-instance MVP (decision D9). Documented limitations:
- The counters live in the JVM. A restart resets them.
- With more than one backend instance each instance counts separately, so the effective limit multiplies by the instance count. App Runner auto-scaling can start more instances, so the maximum instance count must be set to 1 for the MVP or the limit must be re-designed first.
- It does not stop a determined user with several accounts. The AWS Budget alert is the backstop.
- A shared limiter would need new infrastructure (Redis is not approved) or a new library, and would be a separate approved decision.
- Stale per-user entries are evicted so memory stays bounded.

### 4.5 Privacy in logs
Log: user id, purpose, candidate count, pricing bucket, outcome. Never log the address text, labels or coordinates.

---

## 5. API contracts (base path `/api/v1`)

### 5.1 Geocode candidates – `POST /geocoding/addresses/search`
Request:
```json
{ "query": "12 Long Street, Cape Town", "purpose": "LISTING_LOCATION" }
```
- `purpose`: `LISTING_LOCATION` (approved Service Provider only) or `SEARCH_ORIGIN` (approved Service Consumer only).
- Validation: `query` not blank, max 200 chars.

Response 200:
```json
{ "candidates": [
  { "label": "12 Long St, Cape Town, 8001, South Africa",
    "latitude": -33.9226, "longitude": 18.4198,
    "matchScore": 0.97, "placeType": "PointAddress",
    "locality": "Cape Town", "postalCode": "8001", "lowConfidence": false } ] }
```
(Values above are illustrative.) Errors: 400 invalid query, 403 role or approval, 429 `RATE_LIMITED`, 503 `GEOCODING_UNAVAILABLE`.

The candidate coordinates in this response go only to the user who typed the address (for `LISTING_LOCATION` it is their own organisation's address). This is not a public disclosure.

### 5.2 Create and update listing – extended
`CreateFoodListingRequest` gains optional `latitude` and `longitude` (both or neither; ranges and bounding box validated). The existing `POST /food-listings` and `PUT /food-listings/{id}` carry them. Responses for the owner gain `locationConfirmed: boolean`. Responses never contain coordinates.

Rules in `FoodListingService` (same transaction, under the listing lock added in Phase 1):
- Create: if coordinates supplied, validate then write via `ListingLocationRepository.setLocation`.
- Update: if coordinates supplied, validate and set. If not supplied and `exactAddress` changed, `clearLocation`. If not supplied and the address is unchanged, leave as is.
- Publish: `ListingLocationRepository.hasLocation(id)` must be true, otherwise 409 `LOCATION_NOT_CONFIRMED`.

### 5.3 Discovery – `GET /discovery/food-listings`
Query parameters (all optional unless noted):

| Parameter | Meaning | Rule |
|---|---|---|
| `lat`, `lon` | Search origin | Both or neither. Range and bounding-box validated. |
| `radiusKm` | Search radius | Only with an origin. Default `discovery.default-radius-km` (25), 1..`discovery.max-radius-km` (100). |
| `category` | Food category | Existing enum. |
| `delivery` | Delivery arrangement | COLLECTION, FREE_DELIVERY, PAID_DELIVERY |
| `collectBefore` | ISO-8601 instant | Listing deadline must be on or before this value. |
| `page`, `size` | Paging | page ≥ 0, size 1..50, default 20. |

Response 200: a page of
```json
{ "id": "…", "title": "…", "category": "BAKERY", "quantityRemaining": 12,
  "unitOfMeasurement": "loaves", "collectionDeadline": "…", "locationCity": "Cape Town",
  "deliveryArrangement": "COLLECTION", "deliveryFeeRands": null, "distanceKm": 3 }
```
`distanceKm` is present only when an origin was given. It is the exact distance rounded to the nearest whole kilometre and set to `0` for under 0.5 km (shown as "under 1 km"). No exact address, no coordinates.

Errors: 400 bad parameters, 401, 403 (not an approved Service Consumer).

### 5.4 Retiring the old browse endpoint (decision D4)
`GET /food-listings` (the general list) is removed and `BrowseFoodPage` uses the discovery endpoint. `GET /food-listings/{id}` (detail), `/my`, create, update, publish and withdraw stay. The frontend `foodListingService.getAvailable` and its callers are replaced. A test asserts the old list route no longer exists.

---

## 6. Discovery query design

Implemented in `DiscoverySearchRepository` with `NamedParameterJdbcTemplate` (part of the approved Spring Data JPA starter's transitive `spring-jdbc`; no new dependency). The SQL is assembled from fixed fragments. User values are always bound parameters, never concatenated. This also avoids the nullable-enum parameter problem recorded in the hand-off notes: a filter fragment is added only when the filter is present, and the enum is bound as text and cast (`CAST(:category AS food_category)`).

Distance search:
```sql
SELECT f.id, f.title, f.category::text, f.quantity_available - f.quantity_reserved AS quantity_remaining,
       f.unit_of_measurement, f.collection_deadline, f.location_city,
       f.delivery_arrangement::text, f.delivery_fee_rands,
       ST_Distance(f.location, o.point) AS distance_m
FROM food_listings f
CROSS JOIN (SELECT ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography AS point) o
WHERE f.status = 'AVAILABLE'
  AND f.collection_deadline > :now
  AND f.quantity_available - f.quantity_reserved > 0
  AND f.location IS NOT NULL
  AND ST_DWithin(f.location, o.point, :radiusMetres)
  -- optional fragments: AND f.category = CAST(:category AS food_category)
  --                     AND f.delivery_arrangement = CAST(:delivery AS delivery_arrangement)
  --                     AND f.collection_deadline <= :collectBefore
ORDER BY distance_m ASC, f.collection_deadline ASC, f.id ASC
LIMIT :size OFFSET :offset
```
- `ST_MakePoint(x, y)` takes longitude first.
- `ST_DWithin` on `geography` uses the GiST index and measures in metres. `ST_Distance` on `geography` is geodesic metres.
- A matching count query with the same WHERE gives the page total.
- Without an origin: same filters, no `location` predicate, `ORDER BY f.collection_deadline ASC, f.id ASC`, no distance.
- `:now` is bound as a parameter, matching how the existing JPA queries compare `collection_deadline` today. (`collection_deadline` is a `TIMESTAMP` column mapped from `Instant`; the new code follows the existing behaviour and does not change it.)
- Radius is converted to metres in the service, after validation.

---

## 7. Authorisation, security and privacy

- Discovery service method: requires `PlatformRole.SERVICE_CONSUMER` and `OrganisationStatus.APPROVED` (same checks as `DonationRequestService.requireApprovedConsumer`), enforced in the service layer. Suspended or pending organisations get 403.
- Geocode service method: role must match `purpose` (provider for `LISTING_LOCATION`, consumer for `SEARCH_ORIGIN`), organisation approved.
- Listing coordinate writes happen only inside `FoodListingService`, which already requires an approved provider and ownership.
- Public responses (list, detail, discovery) never carry `exact_address` or `location`. The existing `FoodListingResponse` stays free of both. A test asserts the serialized JSON.
- Trilateration risk (documented residual risk, decision D12): repeated searches from different origins could narrow down an address even with rounded distances. Mitigations in place: whole-kilometre rounding, approved-consumer-only access, organisation approval and suspension. Not in place: per-consumer discovery rate limiting and anomaly detection. See `requirements.md` §8.
- Input handling: query length limits, coordinate range checks, no SQL concatenation, no query text in logs.
- IAM (production instance role, least privilege):
```json
{ "Version": "2012-10-17",
  "Statement": [{ "Effect": "Allow",
    "Action": "geo-places:Geocode",
    "Resource": "arn:aws:geo-places:eu-west-1::provider/default" }] }
```
  Only `Geocode` is needed. `Autocomplete`, `Suggest`, `SearchText` and the other actions are not granted.

---

## 8. Transactions and concurrency

- Create, update and publish already run in `@Transactional` methods under the listing row lock (Phase 1). Coordinate writes are part of the same transaction, so a coordinate change cannot interleave with an approval.
- Discovery is `@Transactional(readOnly = true)` and takes no locks. A listing that becomes fully reserved between the search and the user's next click is handled by the existing request validation.
- The geocoding call happens outside any database transaction. The controller or an application service calls the provider before and independently of listing writes, so a slow provider never holds a database lock.

---

## 9. Dependency approval status

| Item | Detail |
|---|---|
| Artifact | `software.amazon.awssdk:geoplaces` |
| Purpose | Server-side calls to Amazon Location Places `Geocode` |
| Approval | Conditional (decision D1): only after the exact pinned BOM version is verified to contain it. The BOM version is not changed without approval. |
| BOM state today | No AWS SDK BOM is pinned in `backend/pom.xml`. Candidate `software.amazon.awssdk:bom:2.59.15` was checked on Maven Central and manages `geoplaces` and `sesv2`. **Product Owner approval of this exact version is requested in task T-01.** |
| Scope | compile (used by one adapter class) |
| Transitives | AWS SDK v2 core, auth, regions, HTTP client. The set is shared with `sesv2`. |
| Isolation | Only `AmazonLocationGeocodingProvider` imports it. Tests use `DisabledGeocodingProvider` and a fake provider and need no AWS access. |
| Alternative | No-dependency REST call with an API key (rejected, see §1.1) |

`pom.xml` is not edited until T-01 is approved.

---

## 10. Frontend design (no new libraries)

- `services/api/geocodingService.ts` and `discoveryService.ts` (centralised API layer).
- Listing form: address field, "Find address" button, candidate list (label plus a warning chip when `lowConfidence`), "Use this location" confirm, confirmed state with a "Change" action. Latitude and longitude are held in form state, not typed by users. Saving sends them.
- Provider dashboard: "Location not confirmed" badge, and the Publish button disabled with the reason.
- Browse page: origin controls ("Use my location" via the browser Geolocation API, or typed address with the same candidate picker), radius select (5, 10, 25, 50, 100 km within the server maximum), category, delivery and collect-before filters, results with `distanceKm`, loading, empty and error states, and a hint to widen the radius when empty.
- Attribution notice (FR-04-11): a short line under the address form and the origin picker, "Address search uses Amazon Location Service. See data sources and attribution." with a link to https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html.
- Browser geolocation requires HTTPS in production (already required).
- The origin lives in client state only. The discovery request sends `lat` and `lon`.

---

## 11. Configuration

```yaml
discovery:
  default-radius-km: 25
  max-radius-km: 100
  max-page-size: 50
geocoding:
  provider: ${GEOCODING_PROVIDER:disabled}        # amazon-location in production
  aws:
    region: ${GEOCODING_AWS_REGION:eu-west-1}
  low-confidence-threshold: 0.80
  rate-limit:
    requests-per-minute: 20
```
`.env.example` and the README document `GEOCODING_PROVIDER` and `GEOCODING_AWS_REGION`. No secrets are involved.

---

## 12. Risks

| Risk | Mitigation |
|---|---|
| Geocoder mislocates an address | Candidates are shown and confirmed by the user; low-confidence warning; no auto-save |
| Cost from repeated clicking | Per-user rate limit (single instance only, limitations in §4.4), AWS Budget alert, no calls in discovery |
| Stored pricing unverified | Outstanding cost item; no free allowance assumed; Budget alert; Product Owner verifies the rate before production use |
| Attribution non-compliance | Notice and link in the UI, README and help text; release checklist items R-1 and R-2 |
| App Runner scales to several instances | Rate limit multiplies; set the maximum instance count to 1 for the MVP (deployment plan) |
| Coordinates leak the exact address | Never returned; distance rounded; consumer-only; residual risk documented (§7, requirements §8) |
| PostGIS missing on a target database | Migration fails fast; checklist step |
| Hibernate and `geography` mismatch | Column unmapped; native SQL; integration tests on real PostGIS |
| Provider outage | Feature degrades to "Find address unavailable"; listings can still be saved as DRAFT |
| Existing listings without coordinates | Stay valid; excluded only from distance search; providers confirm by editing |

---

## 13. Documentation to update on completion
README (new environment variables, PostGIS prerequisite, attribution notice), `.env.example`, `docs/` setup notes, user-facing help or terms text (attribution notice and link), and the release plan (IAM policy, Budget alert, smoke test, instance-count limit). The Spec 03 DRAFT-only editing discrepancy is tracked separately in `.kiro/specs/03-food-listing-management/gaps.md` and is not part of this specification.

---

*Status: APPROVED with decisions D1–D13. Implementation is blocked until `tasks.md` is approved.*
