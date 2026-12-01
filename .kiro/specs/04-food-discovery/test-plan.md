# Specification 04 – Food Discovery
## test-plan.md

**Status:** APPROVED with the Product Owner decisions D1–D13 in `requirements.md` §6. Implementation is blocked until `tasks.md` is approved.
**Covers:** `requirements.md` and `design.md` in this folder

Principles (from the development workflow and security steering):
- Spatial behaviour is tested against the real PostgreSQL/PostGIS database `lastplate_test`. No mocked spatial queries.
- Automated tests never call AWS. The Amazon adapter is covered by unit tests with a stubbed client and by one manual smoke test.
- Integration tests are skipped unless the datasource URL contains "test", and they clean up their own rows (same safeguard as the concurrency tests).
- Test results are reported only after they are run. Manual checks are marked complete only with Product Owner confirmation.

---

## 1. Migration tests (real PostGIS)

| ID | Test | Expected |
|---|---|---|
| M-01 | Application context starts on `lastplate_test` with V008 applied | Startup succeeds, Hibernate `validate` passes with the unmapped `location` column |
| M-02 | `food_listings.location` has type `geography(Point,4326)` | Verified from `information_schema` or `geography_columns` |
| M-03 | GiST index `idx_food_listings_location` exists | Row in `pg_indexes` |
| M-04 | Rows inserted before the migration keep `NULL` location | Listing created through the entity has `location IS NULL` |

---

## 2. Location storage tests (real PostGIS, repository level)

| ID | Test | Expected |
|---|---|---|
| L-01 | `setLocation(id, lat, lon)` then read back | Latitude and longitude equal the saved values within 1e-6 (checks lon/lat order is not swapped) |
| L-02 | `clearLocation(id)` | Column is `NULL` |
| L-03 | `hasLocation(id)` before and after set | false, then true |
| L-04 | Saving the entity (`FoodListing.updateDetails` path) does not erase `location` | Location survives an unrelated edit |

---

## 3. Discovery query tests (real PostGIS)

Fixture: provider organisation and listings at known points around Cape Town, for example the origin at the V&A Waterfront, and listings roughly 2 km, 8 km, 30 km and 60 km away, plus one with `NULL` location. Expected distances are computed in the test with the haversine formula; the tolerance is 0.5% because PostGIS uses the WGS 84 spheroid.

| ID | Test | Expected |
|---|---|---|
| D-01 | Radius 10 km | Only the 2 km and 8 km listings, nearest first |
| D-02 | Radius 100 km | All four located listings, ordered 2, 8, 30, 60 km |
| D-03 | Boundary: listing placed just inside and just outside the radius | Inside returned, outside excluded |
| D-04 | Listing with `NULL` location | Never returned by a distance search |
| D-05 | Same distance tie | Ordered by collection deadline, then id; paging is stable across pages |
| D-06 | Status filter: DRAFT, WITHDRAWN, EXPIRED, FULLY_RESERVED, and AVAILABLE past deadline | Excluded |
| D-07 | Remaining quantity zero while status AVAILABLE | Excluded |
| D-08 | Category filter with distance | Only matching category inside the radius |
| D-09 | Delivery filter with distance | Only matching arrangement |
| D-10 | `collectBefore` filter | Only listings with deadline on or before the value |
| D-11 | All filters together | Intersection |
| D-12 | No origin supplied | Non-spatial browse: includes listings with `NULL` location, ordered by deadline, no distance |
| D-13 | Page total and page content | `totalElements` matches the unpaged count; page size cap enforced |
| D-14 | Southern vs northern hemisphere and a longitude that would differ if lon/lat were swapped | Distances correct (guards the `ST_MakePoint(lon, lat)` order) |
| D-15 | Index use: with `SET enable_seqscan = off`, `EXPLAIN` of the distance query | Plan contains an index scan on `idx_food_listings_location` |
| D-16 | Performance sanity: 10,000 generated listings | Query completes under the NFR-04-02 target (recorded, not asserted against production hardware) |

---

## 4. Service and authorisation tests

Discovery service:
| ID | Test | Expected |
|---|---|---|
| A-01 | Approved Service Consumer searches | Allowed |
| A-02 | Service Provider searches | AccessDenied |
| A-03 | Consumer with PENDING, REJECTED or SUSPENDED status | AccessDenied |
| A-04 | `lat` without `lon` (and the reverse) | 400 validation |
| A-05 | Coordinates outside range or outside the South Africa bounding box | 400 |
| A-06 | `radiusKm` below 1, above the configured maximum, or without origin | 400 |
| A-07 | `size` above 50 or `page` negative | 400 |
| A-08 | Rounded distance rule: 0.4 km shows 0, 1.4 km shows 1, 1.5 km shows 2 | As specified |
| A-09 | Old general browse route `GET /api/v1/food-listings` (list) | No longer mapped (404 or 405). Detail `GET /food-listings/{id}`, `/my`, create, update, publish and withdraw still respond |
| A-10 | Discovery with no origin as a consumer | Non-spatial browse returns listings with and without coordinates, ordered by deadline |

Privacy:
| ID | Test | Expected |
|---|---|---|
| P-01 | Serialize a discovery response and a listing detail response to JSON | No `exactAddress`, `latitude`, `longitude` or `location` keys or values |
| P-02 | Provider's own response | Contains `locationConfirmed` boolean, no coordinates |
| P-03 | Logged output while geocoding and searching (log capture) | No address text, label or coordinates |

Listing coordinate rules (`FoodListingService`, real DB for the rules that touch `location`):
| ID | Test | Expected |
|---|---|---|
| F-01 | Create with valid coordinates | Stored; `locationConfirmed=true` |
| F-02 | Create without coordinates | Valid; `locationConfirmed=false` |
| F-03 | Update with new coordinates | Replaced |
| F-04 | Update changing `exactAddress` without coordinates | Location cleared |
| F-05 | Update leaving `exactAddress` unchanged without coordinates | Location unchanged |
| F-06 | Publish without location | 409 `LOCATION_NOT_CONFIRMED` |
| F-07 | Publish with location | Succeeds |
| F-08 | Existing AVAILABLE listing with `NULL` location | Unchanged, still withdrawable, excluded from distance search only |
| F-09 | Another organisation's listing | Not found / denied (existing ownership rule still holds) |

---

## 5. Geocoding tests (no AWS)

Port and application layer (fake `GeocodingProvider`):
| ID | Test | Expected |
|---|---|---|
| G-01 | Provider user, `LISTING_LOCATION` | Candidates returned |
| G-02 | Consumer user, `SEARCH_ORIGIN` | Candidates returned |
| G-03 | Provider using `SEARCH_ORIGIN`, consumer using `LISTING_LOCATION` | AccessDenied |
| G-04 | Unapproved organisation | AccessDenied |
| G-05 | Blank query, query over 200 characters | 400 |
| G-06 | Provider throws `GeocodingUnavailableException` | 503 `GEOCODING_UNAVAILABLE`; listing save still works without coordinates |
| G-07 | Rate limiter: 21st request in a minute from the same user | 429 `RATE_LIMITED`; another user unaffected; window resets |
| G-07a | Rate limiter memory | Entries for users idle past the window are evicted (bounded memory) |
| G-07b | Limitation is documented | `design.md` §4.4 and the README state that the limit is per instance and App Runner max instances must be 1 for the MVP (documentation check, not automated) |
| G-08 | Save listing | Provider is never called (verify with a mock) |
| G-09 | Discovery search | Provider is never called (verify with a mock) |
| G-10 | `lowConfidence` flag for score below threshold and for non-address place types | Flag set; threshold comes from configuration |

Amazon adapter (stubbed `GeoPlacesClient`, no network):
| ID | Test | Expected |
|---|---|---|
| G-20 | Request built for `LISTING_LOCATION` | `IntendedUse=Storage`, country filter `ZA`, `MaxResults=5` |
| G-21 | Request built for `SEARCH_ORIGIN` | `IntendedUse=SingleUse` |
| G-22 | Response `Position [lon, lat]` mapping | latitude and longitude assigned the right way round |
| G-23 | Empty `ResultItems` | Empty candidate list, not an error |
| G-24 | Throttling, access denied and timeout exceptions | `GeocodingUnavailableException` |
| G-25 | Missing optional fields (no match score, no postal code) | Candidate built with nulls, no exception |

Disabled provider and configuration:
| ID | Test | Expected |
|---|---|---|
| G-30 | `geocoding.provider=disabled` (default) | `DisabledGeocodingProvider` is the active bean; application starts without AWS credentials |
| G-31 | `geocoding.provider=amazon-location` | Adapter bean created with the configured region (context test, client not invoked) |

---

## 6. Frontend tests (React Testing Library)

| ID | Test | Expected |
|---|---|---|
| U-01 | Listing form: "Find address" shows candidates, selecting one shows the confirmed state | Lat/lon included in the save payload |
| U-02 | Low-confidence candidate | Warning shown |
| U-03 | Geocoding unavailable | Helpful message; form can still be saved as DRAFT |
| U-04 | Publish disabled when location is not confirmed | Button disabled with reason |
| U-05 | Browse page: "use my location" (mocked Geolocation) sends `lat`/`lon`/`radiusKm` | Query params correct |
| U-06 | Browse page: typed origin uses the candidate picker, no automatic search calls | One geocode call per click |
| U-07 | Results show `distanceKm`; under 1 km text | As specified |
| U-08 | Loading, empty (suggests wider radius) and error states | Rendered |
| U-09 | Geolocation denied | Fallback to typed address with an explanation |
| U-10 | Address form and search-origin picker | Show the Amazon Location attribution notice with a link to the AWS data-attribution page |
| U-11 | Browse page no longer calls the retired general list endpoint | Only the discovery endpoint is called |

---

## 7. Manual acceptance tests (need AWS access; marked done only with Product Owner confirmation)

Preconditions: `geocoding.provider=amazon-location`, region `eu-west-1`, an IAM identity with `geo-places:Geocode` on `arn:aws:geo-places:eu-west-1::provider/default`.

| ID | Step | Pass when |
|---|---|---|
| S-01 | Geocode 5 real South African addresses (urban Cape Town, Johannesburg, Durban, a rural farm address, an informal-area address) | Top candidate is within a reasonable distance of the true location; the low-confidence warning appears for weak matches |
| S-02 | Create a listing, confirm a candidate, save, publish | Listing visible in discovery from a consumer origin near it |
| S-03 | Change the address, save without picking a new candidate | Listing loses its confirmed location and cannot be republished until reconfirmed |
| S-04 | Consumer searches with radius 5, 25 and 100 km | Results change as expected and are ordered nearest first |
| S-05 | Remove the IAM permission (or set provider to disabled) | "Find address" shows the unavailable message; listing save still works |
| S-06 | CloudWatch / AWS billing view | Geocode calls match the number of clicks; no calls during browsing. Record the pricing bucket header and the actual Stored charge to resolve the outstanding Stored-price cost item. No free allowance is assumed |
| S-07 | Review response bodies in browser dev tools | No exact address or coordinates in discovery responses |
| S-08 | Attribution notice | Notice and link visible in the address form and origin picker; README and help text contain it (Product Owner confirms) |
| S-09 | Rate limit | The 21st "Find address" call within a minute is refused with the rate-limit message |

---

## 8. Commands (CMD, working directory `d:\Hackathon\Kiroween-2026\last-plate\last-plate\backend`)

Prerequisites: PostgreSQL with PostGIS running, database `lastplate_test` created, PostGIS extension created in it (`CREATE EXTENSION postgis;` as a privileged user), `DB_PASSWORD` set if not the default.

```
set JAVA_HOME=C:\Program Files\Java\jdk-21
mvn -B test -Dtest="Discovery*Test,ListingLocation*Test,Geocod*Test,FoodListing*Test"
mvn -B test
```
Frontend (working directory `...\last-plate\frontend`):
```
npm test -- --run
```
Please send back the `Tests run:` summary lines and any `[ERROR]` lines with the failing test name.

---

## 9. Exit criteria
- All automated tests in §1–§6 pass in a run I have seen the output of.
- Full backend and frontend suites pass.
- Manual tests S-01 to S-09 are completed and confirmed by the Product Owner.
- Acceptance criteria in `requirements.md` §7 are ticked only against that evidence.

---

*Status: APPROVED with decisions D1–D13. Implementation is blocked until `tasks.md` is approved.*
