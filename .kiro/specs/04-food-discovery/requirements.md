# Specification 04 – Food Discovery
## requirements.md

**Status:** APPROVED by the Product Owner with the decisions recorded in §6. Implemented in Phases A to D; Phase E documentation done. Not release-ready: see §7 and `release-status.md`.
**Priority:** P0 (required before release)
**Depends on:** Spec 03 (Food Listing Management), Spec 02 (Organisation approval)
**Sources:** PRD_LastPlate.md, SAD_LastPlate.md §6.4, TIP_LastPlate.md (geographical storage, nearby search, distance filtering), Kiro-Specification_LastPlate.md (Specification 04 scope)

Product Owner decisions already recorded for this specification:
- Listing coordinates are added through a new Flyway migration.
- Coordinates are stored in one PostGIS `geography(Point,4326)` column with a GiST index. There is no second coordinate representation.
- Existing listings stay valid with `NULL` coordinates. Coordinates are never inferred from city names.
- Addresses are geocoded with Amazon Location Service Places (Geocode) in `eu-west-1`, server-side, with IAM credentials.
- On create and update the address is geocoded, shown to the user for confirmation, and only the confirmed coordinates are saved.
- Discovery searches never call the geocoder.
- Geocoding sits behind an interface so the provider can be replaced.

---

## 1. Scope

In scope:
- Listing coordinates (storage, validation, confirmation flow)
- Server-side address geocoding with user confirmation
- PostGIS distance search with a configurable radius and distance ordering
- Category, collection-deadline and delivery-arrangement filters
- Listing detail and address privacy
- Service Consumer authorisation for discovery

Out of scope (not approved, not built):
- Maps or map libraries in the UI
- Geocoding during discovery searches
- Batch or automatic geocoding of existing listings
- Storing organisation coordinates (deferred, decision D5)
- Routing distance or travel time (distance is straight-line geodesic distance)
- Any new frontend library

---

## 2. Functional Requirements

### FR-04-01: Listing coordinates
- A food listing may have one confirmed coordinate (latitude, longitude) stored as `geography(Point,4326)`.
- Coordinates are optional in the schema. Listings created before this specification have none.
- Coordinates are only ever set from a position the user confirmed (FR-04-03). They are never derived from the city name.
- Latitude must be within -90..90 and longitude within -180..180. For the MVP both must also fall inside the South Africa bounding box (lat -35.0..-22.0, lon 16.0..33.0, which covers Lesotho and Eswatini); anything else is rejected with 400.
- Latitude and longitude are supplied together or not at all.

### FR-04-02: Address geocoding (server-side)
- An authenticated, approved organisation user can request address candidates for a typed address.
- The backend calls the geocoding provider; the browser never receives provider credentials and never calls AWS.
- The query is limited to 200 characters (provider limit) and the search is restricted to South Africa.
- The response contains at most 5 candidates. Each has a display label, latitude, longitude, match score (0.0..1.0 when the provider supplies it), place type, locality and postal code.
- A candidate with a low match score or a non-address place type (for example only a locality or postal code) is flagged `lowConfidence`. The UI warns the user. The user decides.
- The endpoint is limited per user (see NFR-04-03).
- If the provider is unavailable the endpoint returns 503 `GEOCODING_UNAVAILABLE`. Listing creation and editing still work without coordinates.

### FR-04-03: Confirmation before saving
- On create and update the provider user types the address, requests candidates, picks one and confirms it. The confirmed latitude and longitude are sent with the listing.
- The backend saves only coordinates supplied with the save request. It does not geocode during save.
- If the exact address of an existing listing changes and no new coordinates are supplied, the stored coordinates are cleared. A stale position for a different address must not remain.
- Publishing a DRAFT listing requires confirmed coordinates (decision D3).

### FR-04-04: Distance-based discovery
- Approved Service Consumers search with an origin (latitude, longitude) and a radius.
- Results include only listings that are AVAILABLE, not past their collection deadline, with remaining quantity greater than zero, and with coordinates inside the radius.
- Results are ordered by exact distance ascending, then collection deadline ascending, then id (stable paging).
- Radius is in kilometres. The default and maximum are configuration values (default 25 km, maximum 100 km, both configurable). A value outside 1..maximum returns 400.
- The origin comes from the request. It is either the browser's location or a position the consumer confirmed from a typed address. The server does not geocode the origin during search.
- If no origin is supplied the endpoint still works as a non-spatial browse (all matching listings, ordered by collection deadline, no distance). It includes listings that have no coordinates.

### FR-04-05: Filters
- Category (existing enum), delivery arrangement (COLLECTION, FREE_DELIVERY, PAID_DELIVERY) and "collect before" deadline.
- All filters combine with the distance search and with each other.
- Pagination: page and size, size capped at 50.

### FR-04-06: Address and location privacy
- Discovery results and listing detail never include the exact address or the stored coordinates.
- Results show the approximate location (city) and a distance rounded to the nearest whole kilometre (`distanceKm`), shown as under 1 km when less than 0.5 km. Rounding reduces the chance that repeated searches from chosen origins reveal the exact address.
- The exact address stays hidden until the donation request is approved (existing Spec 05 rule, unchanged).
- Logs must not contain typed addresses, coordinates or candidate labels.

### FR-04-07: Listing detail
- A consumer can open a listing from discovery. The existing public detail response applies, with `distanceKm` added when the consumer supplies an origin.

### FR-04-08: Authorisation
- Discovery requires an authenticated user whose organisation is an APPROVED Service Consumer. Providers, unapproved organisations and suspended organisations receive 403.
- The geocode endpoint is available to approved Service Providers (listing location, stored use) and approved Service Consumers (search origin, single use, never stored).
- Authorisation is enforced in the backend service layer.

### FR-04-09: Provider experience
- The listing form shows the address field with a "Find address" action, the candidate list, and a clear confirmed state.
- A listing without confirmed coordinates shows a "Location not confirmed" notice on the provider's dashboard and cannot be published.
- Existing listings are never changed automatically. A provider confirms the location by editing the listing.

### FR-04-10: Consumer experience
- The browse page offers: use my location, or type an address and pick a candidate; radius; category; delivery arrangement; collect-before date.
- Loading, empty and error states are handled. Showing no results for a radius suggests widening the radius.
- The general `GET /api/v1/food-listings` browse endpoint is retired. The browse page uses the consumer-only discovery endpoint.

### FR-04-11: AWS Location data-attribution notice
- AWS requires that end users receive notice, in a reasonably conspicuous manner, of the Amazon Location data sources, with a link to https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html (for example through the end-user terms). It also points to Section 82 of the AWS Service Terms.
- The application shows a short notice with that link wherever geocoded addresses are used: the listing address form and the consumer search-origin picker. The same notice goes into the README and the user-facing terms or help text.
- The notice is a release checklist item (see `tasks.md`, release items R-1 and R-2).
- The MVP renders no AWS map, so no map attribution control is needed. If a map is added later, the attribution shown by the map control must be kept.

---

## 3. Non-Functional Requirements

- **NFR-04-01 Provider replaceability:** application code depends on a `GeocodingProvider` interface. The Amazon adapter is the only class that references AWS types.
- **NFR-04-02 Performance:** the distance query must use the GiST index (verified in a test). Target under 300 ms for a search over 10,000 listings on the production instance size, to be confirmed during release testing.
- **NFR-04-03 Cost control:** the geocode endpoint is limited per user (20 requests per minute, in memory, single instance MVP; limitations in `design.md` §4.4). Only user-triggered "Find address" actions call the provider. Provider timeouts are short (5 s call timeout, at most 2 retries). An AWS Budget alert covers Amazon Location. **No free allowance is assumed for Stored requests.** The Stored (persisted-result) rate is an outstanding cost item until its exact price is verified.
- **NFR-04-04 Resilience:** a provider outage degrades only the "Find address" feature.
- **NFR-04-05 Security:** least-privilege IAM (`geo-places:Geocode` on `provider/default` in `eu-west-1`), credentials from the default AWS provider chain (instance role in production), no credentials in code or committed configuration.
- **NFR-04-06 Data minimisation:** only latitude and longitude are persisted from a geocode result. The label, place id and score are not stored.

---

## 4. Business Rules

1. Only a position the user confirmed is stored. Nothing is inferred.
2. Coordinates describe the exact collection location, so they are as private as the exact address.
3. Existing listings without coordinates remain valid and are excluded from distance search only.
4. A changed address invalidates its coordinates.
5. Discovery never triggers geocoding.
6. One geocoding provider is active at a time; it is selected by configuration.

---

## 5. Dependencies and Approvals Needed

| Item | Status |
|---|---|
| New Flyway migration `V008__listing_location.sql` | Approved with the design. Not yet created. |
| `software.amazon.awssdk:geoplaces` (AWS SDK for Java v2) | **Conditionally approved.** Approved only after the exact AWS SDK BOM version pinned in the project is verified to contain it. The BOM version must not be changed without Product Owner approval. See the BOM finding below. |
| New package `infrastructure/geocoding` | Approved |
| Existing `hibernate-spatial` dependency | Already present; not used by this design |
| PostGIS extension on `lastplate_test`, `lastplate_dev` and production RDS | Must exist before the migration runs |
| IAM role with `geo-places:Geocode` | Manual AWS action |
| Amazon Location Stored-request price | **Outstanding cost item.** Exact rate not yet verified. No free-tier allowance (including the Core allowance) is assumed to cover Stored requests. |

**BOM finding (checked 1 December 2026):** `backend/pom.xml` does not currently pin any AWS SDK BOM. No `software.amazon.awssdk` dependency or `dependencyManagement` entry exists, because the SES adapter has not been implemented. The condition "verify the BOM version already pinned" therefore cannot be met yet. Verification on Maven Central shows that `software.amazon.awssdk:bom:2.59.15` (the latest release listed) manages both `geoplaces` and `sesv2`. Task T-01 asks the Product Owner to approve pinning a specific BOM version (candidate: 2.59.15) before any `pom.xml` edit.

---

## 6. Product Owner Decisions (recorded)

| # | Decision |
|---|---|
| D1 | `geoplaces` approved only after verifying that the exact BOM version pinned in the project contains it. The BOM version is not changed without approval. |
| D2 | `infrastructure/geocoding` package approved. |
| D3 | Publishing requires confirmed coordinates. Already-published listings without coordinates stay valid, appear in non-spatial browse only, and are excluded from distance search. |
| D4 | The general `GET /api/v1/food-listings` browse endpoint is retired in favour of consumer-only `GET /api/v1/discovery/food-listings`. |
| D5 | Organisation coordinates are deferred. |
| D6 | Distance is rounded to the nearest kilometre. |
| D7 | Default radius 25 km, maximum 100 km, both configurable. |
| D8 | `IntendedUse=Storage` for persisted listing coordinates; `SingleUse` for consumer search origins, which are never stored. |
| D9 | In-memory per-user rate limit for the single-instance MVP, with its limitations documented. |
| D10 | Stored pricing is an outstanding cost item. No free allowance is assumed to cover Stored requests. |
| D11 | The AWS Location data-attribution notice is a release checklist item and appears in relevant user-facing documentation. |
| D12 | The residual location-privacy risk stays documented (see §8). |
| D13 | The Spec 03 discrepancy (DRAFT-only editing in the requirements vs. the current implementation) is tracked as a separate implementation gap in `.kiro/specs/03-food-listing-management/gaps.md`. It does not block Spec 04. |

---

## 7. Acceptance Criteria

Status of each criterion, updated in Phase E (task T-52) using only evidence reported by the Product Owner. The criteria themselves are unchanged.

Legend:
- **[x] Verified** – covered by automated tests that the Product Owner reports as passing (backend suite: 189 tests, 0 failures, 0 errors, 0 skipped; frontend: 59 tests passing and `npm run build` succeeding, as reported before the Phase E footer and its test were added).
- **[~] Partly verified** – automated evidence exists for part of the criterion; the rest is open (named in the note).
- **[ ] Not verified** – open, or no evidence yet.

I have not seen the individual test outputs; "verified" rests on the Product Owner's reported suite results and on which tests exist for the criterion. Manual items are marked only after the Product Owner confirms them.

- [~] Migration `V008` applies cleanly to `lastplate_test`, `lastplate_dev` and a copy of production-shaped data. Existing listings keep `NULL` coordinates. — *Verified on `lastplate_test` (tests M-01 to M-04). Not confirmed on `lastplate_dev`; not tried on production-shaped data.*
- [~] A provider can geocode an address, pick a candidate and save a listing with confirmed coordinates. — *Verified with a stubbed provider (F-01, G-01, G-20 to G-25, frontend U-01). Not verified against real Amazon Location (smoke tests S-01, S-02).*
- [x] Saving a listing never calls the geocoder. — *`FoodListingNeverGeocodesTest` (G-08) and the frontend form test.*
- [x] Changing the exact address without new coordinates clears the stored coordinates. — *F-04, F-05.*
- [x] A listing without coordinates cannot be published. — *F-06, F-07; frontend U-04.*
- [x] A consumer search with an origin returns only listings inside the radius, nearest first. — *D-01 to D-03, D-05, D-14.*
- [x] Listings with `NULL` coordinates never appear in a distance search. — *D-04; also at endpoint level.*
- [x] Expired, withdrawn, draft and fully reserved listings never appear. — *D-06, D-07.*
- [x] Category, delivery and deadline filters work alone and together with distance. — *D-08 to D-11.*
- [~] Results and listing detail contain no exact address and no coordinates; distance is rounded to whole kilometres. — *Verified for discovery results (P-01 on the serialized response, A-08 rounding). The listing detail response has no address or coordinate fields, but no test checks it, and requirement FR-04-07 (`distanceKm` on the detail response) is NOT implemented. See `release-status.md` (open items 1 and 2).*
- [x] Providers and unapproved or suspended organisations cannot use discovery (403). — *A-02, A-03 and the endpoint test.*
- [x] `GET /api/v1/food-listings` (general browse) no longer exists; detail, `/my`, create, update, publish and withdraw still work. — *A-09 (route mapping and 405).*
- [~] Geocode requests are limited per user, and a provider outage returns 503 without breaking listing save. — *The limiter (G-07), the outage handling (G-06, G-24) and saving without the geocoder are verified. No endpoint-level test checks the HTTP 429 and 503 responses.*
- [~] The distance query uses the GiST index. — *Local verification: `DiscoveryQueryPlanTest` passed (`FINDINGS: none`). On local PostgreSQL with about 10,000 fixture listings, the GiST index is valid and ready and the planner chose it naturally, under normal planner settings, for the 5 km, 25 km, 100 km and 5 km plus category searches (0.419, 8.576, 19.219 and 0.525 ms). Evidence is recorded in `performance-evidence.md`. Production verification: NOT done. Planner choices depend on data size, so the same check must be repeated on production-sized data on Amazon RDS (release item R-10, open). Partly verified until R-10 is closed.*
- [ ] Logs contain no addresses or coordinates. — *Written to avoid it, but no log-capture test exists (P-03 not written). Not verified.*
- [~] The AWS Location data-attribution notice with its link is shown in the address form and search-origin picker, and is in the README and user-facing help text. — *UI verified by tests (U-10). The README, `docs/DISCOVERY_AND_GEOCODING_SETUP.md` and a footer on every page were added in Phase E; they are written but not yet confirmed by the Product Owner (release items R-1, R-2). The project has no separate help or terms page.*
- [~] No dependency is added without the approvals in §5. The BOM version pinned in `pom.xml` is the one the Product Owner approved. — *`pom.xml` pins BOM 2.59.15 and adds only `geoplaces`, as approved. The Product Owner has not yet confirmed a review of the `pom.xml` change.*
- [ ] The Stored-pricing cost item is resolved or explicitly accepted by the Product Owner before production use. — *Open (R-3). The exact Stored rate has not been verified.*
- [ ] Manual smoke test against real Amazon Location in `eu-west-1` is completed and confirmed by the Product Owner. — *Not done (S-01 to S-09, R-8).*

---

## 8. Residual Risk: Location Privacy (documented, accepted on approval)

Coordinates describe the exact collection point. They are never returned by any API, and distances are rounded to whole kilometres. A determined approved consumer could still run many searches from different origins and narrow down a listing's location. Mitigations in place: access limited to approved Service Consumers, whole-kilometre rounding, organisation approval and suspension, and the audit of organisation membership. Not in place: per-consumer discovery rate limiting and anomaly detection. The risk is recorded here and in `design.md` §7, and may be revisited after release.

---

## 9. Known Limitations (documented)

- Distance is straight-line (geodesic) distance, not travel time.
- The geocode rate limit is held in memory per backend instance. It resets on restart and is not shared between instances. It is suitable for the single-instance MVP only. Scaling to several instances needs a shared limiter, which is a separate approved decision.
- Geocoding accuracy for informal or rural South African addresses is unverified until the manual smoke test.

---

*Status: APPROVED with decisions D1–D13. Implemented in Phases A to D and documented in Phase E. NOT release-ready: see the open items in `release-status.md` and the unticked or partly ticked criteria in section 7.*
