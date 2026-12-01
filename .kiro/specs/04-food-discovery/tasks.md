# Specification 04 – Food Discovery
## tasks.md

**Status:** PROPOSED – awaiting Product Owner approval. Nothing below has been started.
**Based on:** `requirements.md`, `design.md`, `test-plan.md` (approved with decisions D1–D13)

Rules for execution:
- Tasks run one at a time in the order given unless marked independent. After each phase I report files changed, test results and blockers.
- I will not edit `pom.xml`, migrations, application code or the database schema until this list is approved. I will not edit `pom.xml` for the SDK until T-01 is approved.
- No commit or push without separate approval.
- A task is marked done only when its tests have run and I have seen the output. Manual tasks are marked done only with your confirmation.
- Where my shell fails, I give exact CMD commands and the working directory. Backend commands run from `d:\Hackathon\Kiroween-2026\last-plate\last-plate\backend`, frontend commands from `d:\Hackathon\Kiroween-2026\last-plate\last-plate\frontend`.

---

## Progress log (updated by Kiro; items marked done only with test evidence I have seen)

| Task | State |
|---|---|
| T-00, T-01, T-02 | Done (confirmed by the Product Owner: PostGIS 3.7 in both databases, BOM 2.59.15 approved, `lastplate_dev_before_v008.backup` 42,017 bytes) |
| T-10 to T-14 | **Done.** Phase A verified by the Product Owner: focused tests 30 run, 0 failures, 0 errors, 0 skipped; full backend suite 96 run, 0 failures, 0 errors, 0 skipped |
| T-20 | Code written (BOM `2.59.15` imported in `dependencyManagement`, `geoplaces` added, no other dependency touched). **Not yet built** |
| T-21 to T-25 | Code written, **not yet run** |
| T-26 | Tests written, **awaiting your run** (Phase B command below) |
| Phase C onward | Not started. Blocked on Phase B test results |

---

## Phase 0 – Decisions and prerequisites (no code)

| ID | Task | Owner | Outcome |
|---|---|---|---|
| T-00 | Confirm PostGIS is installed in `lastplate_test` and `lastplate_dev` (`SELECT PostGIS_Version();` in each) | Product Owner | Confirmed versions recorded. If missing: `CREATE EXTENSION postgis;` as a privileged user |
| T-01 | Approve pinning `software.amazon.awssdk:bom:2.59.15` (verified on Maven Central to manage `geoplaces` and `sesv2`), or name a different version. The same BOM entry will be used for SES later. | Product Owner | Exact BOM version approved. Without this, Phase B cannot start |
| T-02 | Take a `pg_dump` backup of `lastplate_dev` before first start with V008 | Product Owner | Backup exists |

Phases A, C and the frontend tasks do not depend on T-01. Phase B depends on T-01.

---

## Phase A – Listing coordinates (database and listing rules)

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-10 | Migration `V008__listing_location.sql`: nullable `geography(Point,4326)` column, GiST index, comment | `backend/src/main/resources/db/migration/V008__listing_location.sql` | T-00 | Applies cleanly; existing rows keep `NULL`; Hibernate `validate` passes |
| T-11 | `ListingLocationRepository` with native SQL: `setLocation`, `clearLocation`, `hasLocation`, `findLocationConfirmedIds(ids)`; `ST_MakePoint(lon, lat)` order | `modules/foodlisting/infrastructure/persistence/ListingLocationRepository.java` | T-10 | Round-trips latitude and longitude correctly |
| T-12 | Coordinate validation (range, South Africa bounding box, both-or-neither) | `modules/foodlisting/domain/...` (value object or validator) | none | Invalid input rejected with 400 |
| T-13 | Extend `CreateFoodListingRequest` and `FoodListingService`: save confirmed coordinates on create and update; clear on address change without new coordinates; publish requires coordinates (`409 LOCATION_NOT_CONFIRMED`); add `locationConfirmed` to the owner's responses; never return coordinates | `CreateFoodListingRequest.java`, `FoodListingService.java`, `FoodListingResponse.java`, `FoodListingController.java`, `GlobalExceptionHandler.java` | T-10..T-12 | Rules F-01 to F-09 pass |
| T-14 | Tests M-01..M-04, L-01..L-04, F-01..F-09 (real PostgreSQL/PostGIS on `lastplate_test`) | `backend/src/test/java/...` | T-10..T-13 | All pass |

Phase A test command (CMD, backend directory):
```
set JAVA_HOME=C:\Program Files\Java\jdk-21
mvn -B test -Dtest="ListingLocation*Test,FoodListing*Test"
```

---

## Phase B – Geocoding (needs T-01)

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-20 | Add the AWS SDK BOM (`dependencyManagement`, version from T-01) and `software.amazon.awssdk:geoplaces` to `pom.xml`, with a comment on its purpose. Confirm the BOM contains `geoplaces` before saving (record the check). | `backend/pom.xml` | T-01 | Project builds; no other dependency changes |
| T-21 | `GeocodingProvider` port, `GeocodeCandidate`, `GeocodePurpose`, `GeocodingUnavailableException`, `InvalidGeocodeQueryException` | `infrastructure/geocoding/*.java` | none | Compiles; no AWS types in the port |
| T-22 | `DisabledGeocodingProvider` (default) and properties (`geocoding.*`, `discovery.*`) in `application.yml`, `application-local.yml`, `application-test.yml`; `.env.example` entries | `infrastructure/geocoding`, `infrastructure/configuration`, resources | T-21 | App starts with no AWS credentials |
| T-23 | `AmazonLocationGeocodingProvider`: region `eu-west-1`, `IncludeCountries=ZA`, `MaxResults=5`, `IntendedUse=Storage` for `LISTING_LOCATION` and `SingleUse` for `SEARCH_ORIGIN`, `[lon, lat]` mapping, timeouts, exception mapping, no address or coordinates in logs | `infrastructure/geocoding/AmazonLocationGeocodingProvider.java` | T-20, T-21 | Adapter tests G-20..G-25 pass with a stubbed client |
| T-24 | `GeocodeRateLimiter` (in memory, per user, eviction) | `infrastructure/geocoding/GeocodeRateLimiter.java` | T-21 | G-07, G-07a pass |
| T-25 | `GeocodingService` (role by purpose, approval check, query validation, low-confidence flag) and `GeocodingController` `POST /api/v1/geocoding/addresses/search`; 429 and 503 error codes | `modules/foodlisting` or `infrastructure/web` (final location confirmed during implementation within the approved structure), `GlobalExceptionHandler.java` | T-21..T-24 | G-01..G-10 pass; geocoder never called on save or search |
| T-26 | Tests G-01..G-10, G-20..G-25, G-30, G-31 | tests | T-20..T-25 | All pass, no AWS access needed |

Phase B test command:
```
mvn -B test -Dtest="Geocod*Test,AmazonLocation*Test"
```

---

## Phase C – Discovery

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-30 | `DiscoverySearchRepository` with `NamedParameterJdbcTemplate`: distance query, non-spatial query, count query; fixed SQL fragments, bound parameters | `modules/discovery/infrastructure/persistence/DiscoverySearchRepository.java` | T-10 | D-01..D-14 pass on real PostGIS |
| T-31 | `DiscoveryService`: approved Service Consumer check, parameter validation, radius conversion, distance rounding, DTO mapping (no address, no coordinates) | `modules/discovery/application/service/DiscoveryService.java`, DTOs | T-30, T-22 | A-01..A-08, A-10, P-01 pass |
| T-32 | `DiscoveryController` `GET /api/v1/discovery/food-listings` | `modules/discovery/infrastructure/web/DiscoveryController.java` | T-31 | Endpoint returns pages as specified |
| T-33 | Retire `GET /api/v1/food-listings` (list) and its service method, leaving detail, `/my`, create, update, publish and withdraw. Update affected tests | `FoodListingController.java`, `FoodListingService.java`, tests | T-32 | A-09 passes; resolves GAP-03-02 |
| T-34 | Query-plan and performance tests D-15, D-16 | tests | T-30 | Plan uses the GiST index with `enable_seqscan=off`; timing recorded |

Phase C test command:
```
mvn -B test -Dtest="Discovery*Test,FoodListing*Test"
mvn -B test
```
The second command runs the full backend suite, including the Phase 1 concurrency tests.

---

## Phase D – Frontend (no new libraries)

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-40 | `geocodingService.ts`, `discoveryService.ts`, types; remove the `getAvailable` call of the retired endpoint | `frontend/src/services/api/*`, `frontend/src/types/*` | T-25, T-32 | Typed API layer |
| T-41 | Attribution notice component (link to the AWS data-attribution page) | `frontend/src/components/common/` | none | U-10 |
| T-42 | Listing form: "Find address", candidate list, low-confidence warning, confirmed state, unavailable message | listing feature components | T-40, T-41 | U-01..U-03 |
| T-43 | Provider dashboard: "Location not confirmed" badge, Publish disabled with reason | listing feature components | T-13, T-40 | U-04 |
| T-44 | Browse page: use my location, typed origin with candidate picker, radius, category, delivery, collect-before, `distanceKm`, loading, empty and error states | `frontend/src/features/discovery/BrowseFoodPage.tsx` | T-40, T-41 | U-05..U-09, U-11 |
| T-45 | Frontend tests U-01..U-11 | `*.test.tsx` | T-42..T-44 | All pass |

Phase D test command (frontend directory):
```
npm test -- --run
```

---

## Phase E – Documentation and release items

| ID | Task | Expected outcome |
|---|---|---|
| T-50 | README: new environment variables (`GEOCODING_PROVIDER`, `GEOCODING_AWS_REGION`), PostGIS prerequisite, the in-memory rate-limit limitation and the one-instance constraint, and the attribution notice | Documentation matches behaviour |
| T-51 | Update `.env.example`, `application*.yml` comments, `docs/` setup notes | Consistent |
| T-52 | Update Spec 04 acceptance checklists using only test evidence I have seen, and mark manual items only after your confirmation | Honest checklist |
| T-53 | Add an Amazon Location data-attribution line to the user-facing help or terms text (wherever the project keeps end-user text) | R-1 done |

### Release checklist items created by this specification

| ID | Item | Owner |
|---|---|---|
| R-1 | Attribution notice with a link to https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html is visible in the address form, search-origin picker, README and user-facing help or terms text | Kiro implements; Product Owner confirms |
| R-2 | Product Owner confirms the notice meets the AWS requirement to give end users a reasonably conspicuous notice (and reviews Section 82 of the AWS Service Terms) | Product Owner |
| R-3 | Verify the exact Amazon Location **Stored** request price and record it. No free allowance is assumed to cover Stored requests. | Product Owner |
| R-4 | Create an AWS Budget alert covering Amazon Location Service | Product Owner (AWS console) |
| R-5 | Create the production IAM policy: `geo-places:Geocode` on `arn:aws:geo-places:eu-west-1::provider/default`, attached to the backend instance role only | Product Owner (AWS console), policy text from Kiro |
| R-6 | Set the App Runner maximum instance count to 1 while the rate limiter is in memory | Product Owner (AWS console) |
| R-7 | Confirm PostGIS exists on the production RDS database before deploying V008 | Product Owner |
| R-8 | Run manual smoke tests S-01..S-09 with real South African addresses and confirm the results | Product Owner |
| R-9 | Review the documented residual location-privacy risk (`requirements.md` §8) before release | Product Owner |

---

## Separate tracked item (not part of this task list)

- **GAP-03-01** Spec 03 DRAFT-only editing discrepancy: `.kiro/specs/03-food-listing-management/gaps.md`. Needs a Product Owner decision, then its own task and tests.

---

## What I need from you to start

1. Approve this task list (or tell me what to change).
2. Answer T-01: approve pinning `software.amazon.awssdk:bom:2.59.15`, or name another version.
3. Confirm T-00 (PostGIS present in `lastplate_test` and `lastplate_dev`) when you have checked it.

*Status: PROPOSED – implementation has not started.*
