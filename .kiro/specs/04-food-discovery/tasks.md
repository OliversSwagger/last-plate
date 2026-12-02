# Specification 04 – Food Discovery
## tasks.md

**Status:** Phases 0, A, B, C, D and E are COMPLETE as far as automated verification goes, as reported by the Product Owner (backend 189 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS; frontend 61 tests in 10 files and a successful `npm run build`). The documents written in Phase E have not been formally reviewed by the Product Owner. Spec 04 is NOT release-ready: see `release-status.md`.
**Based on:** `requirements.md`, `design.md`, `test-plan.md` (approved with decisions D1–D13; unchanged by this revision)

Rules for execution:
- Tasks run one at a time in the order given unless marked independent. After each phase I report files changed, test results and blockers.
- I do not edit `pom.xml`, migrations, application code or the database schema outside an approved task. `pom.xml` changes beyond the approved BOM `2.59.15` and `geoplaces` need new approval.
- No commit or push without separate approval.
- A task is marked done only when its tests have run and I have seen the output. Manual tasks are marked done only with your confirmation.
- A failed task stops the phase. I report the failure and do not proceed past it.
- Where my shell fails, I give exact CMD commands and the working directory. Backend commands run from `d:\Hackathon\Kiroween-2026\last-plate\last-plate\backend`, frontend commands from `d:\Hackathon\Kiroween-2026\last-plate\last-plate\frontend`.

---

## Progress log (updated by Kiro; items marked done only with test evidence reported by the Product Owner)

| Task | State |
|---|---|
| T-00, T-01, T-02 | **Done.** Confirmed by the Product Owner: PostGIS 3.7 in `lastplate_test` and `lastplate_dev`; BOM 2.59.15 approved; `lastplate_dev_before_v008.backup` exists (42,017 bytes) |
| T-10 to T-14 (Phase A) | **Done.** Verified by the Product Owner: focused tests 30 run, 0 failures, 0 errors, 0 skipped; full backend suite 96 run, 0 failures, 0 errors, 0 skipped |
| T-20 to T-26 (Phase B) | **Done.** Verified by the Product Owner: the focused Phase B tests (33) and the full 129-test backend suite passed |
| Phase C (T-30 to T-34) | **Done.** Full backend suite verified by the Product Owner: 189 tests run, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS (includes the Phase C tests). T-34 plan evidence reviewed by the Product Owner (`FINDINGS: none`, index valid and ready, natural GiST use for the 5 km, 25 km, 100 km and 5 km + category searches, 0.419 / 8.576 / 19.219 / 0.525 ms) and recorded in `performance-evidence.md`. Local PostgreSQL and about 10,000 fixture listings only |
| Phase D (T-40 to T-45) | **Done.** Verified by the Product Owner: frontend tests passing and `npm run build` (TypeScript and Vite production build) succeeded. Latest reported run: 61 tests across 10 files |
| Phase E (T-50 to T-53) | **Done and verified as far as tests and build go.** T-50 (README), T-51 (setup notes, config comments), T-52 (acceptance checklist) and T-53 (footer attribution notice and `AppLayout.test.tsx`) are written. The Product Owner reports the frontend run with the footer test (61 tests, 10 files), the build, and the backend suite all passing. The Phase E documents themselves have not been formally reviewed or approved. See `release-status.md` for what is still open. **Spec 04 is not release-ready.** |

Implementation notes for Phases A and B (where the delivered code differs from the wording of the task tables below):
- T-11: the repository method is `findIdsWithLocation(ids)` (the table says `findLocationConfirmedIds`). There is deliberately no method that reads coordinates back.
- T-22: the backend has no `.env.example`. The new variables (`GEOCODING_PROVIDER`, `GEOCODING_AWS_REGION`) are documented in `application.yml` comments and are added to the README in T-50.
- T-25: delivered as `AddressSearchService` and `GeocodingController` in the `discovery` module (`modules/discovery/...`), with DTOs `AddressSearchRequest` and `AddressSearchResponse`. The error codes are 429 `RATE_LIMITED` and 503 `GEOCODING_UNAVAILABLE`.
- T-26: tests are `AmazonLocationGeocodingProviderTest`, `GeocodeRateLimiterTest`, `AddressSearchServiceTest`, `GeocodingConfigurationTest` and `FoodListingNeverGeocodesTest`. G-09 (search never calls the geocoder) is not covered yet; it belongs to Phase C (T-31 tests).

---

## Phase 0 – Decisions and prerequisites (no code) – DONE

| ID | Task | Owner | Outcome |
|---|---|---|---|
| T-00 | Confirm PostGIS is installed in `lastplate_test` and `lastplate_dev` (`SELECT PostGIS_Version();` in each) | Product Owner | Done: PostGIS 3.7 in both |
| T-01 | Approve pinning `software.amazon.awssdk:bom:2.59.15` (verified on Maven Central to manage `geoplaces` and `sesv2`). The same BOM entry will be used for SES later. | Product Owner | Done: 2.59.15 approved |
| T-02 | Take a `pg_dump` backup of `lastplate_dev` before first start with V008 | Product Owner | Done |

---

## Phase A – Listing coordinates (database and listing rules) – DONE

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
mvn -B test -Dtest="GeoCoordinatesTest,ListingLocation*Test,FoodListing*Test"
```

---

## Phase B – Geocoding – DONE

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-20 | Add the AWS SDK BOM (`dependencyManagement`, version from T-01) and `software.amazon.awssdk:geoplaces` to `pom.xml`, with a comment on its purpose. Confirm the BOM contains `geoplaces` before saving (record the check). | `backend/pom.xml` | T-01 | Project builds; no other dependency changes |
| T-21 | `GeocodingProvider` port, `GeocodeCandidate`, `GeocodePurpose`, `GeocodingUnavailableException`, `InvalidGeocodeQueryException` | `infrastructure/geocoding/*.java` | none | Compiles; no AWS types in the port |
| T-22 | `DisabledGeocodingProvider` (default) and properties (`geocoding.*`, `discovery.*`) in `application.yml`, `application-local.yml`, `application-test.yml` | `infrastructure/geocoding`, resources | T-21 | App starts with no AWS credentials |
| T-23 | `AmazonLocationGeocodingProvider`: region `eu-west-1`, `IncludeCountries=ZA`, `MaxResults=5`, `IntendedUse=Storage` for `LISTING_LOCATION` and `SingleUse` for `SEARCH_ORIGIN`, `[lon, lat]` mapping, timeouts, exception mapping, no address or coordinates in logs | `infrastructure/geocoding/AmazonLocationGeocodingProvider.java` | T-20, T-21 | Adapter tests G-20..G-25 pass with a stubbed client |
| T-24 | `GeocodeRateLimiter` (in memory, per user, eviction) | `infrastructure/geocoding/GeocodeRateLimiter.java` | T-21 | G-07, G-07a pass |
| T-25 | Address search service (role by purpose, approval check, query validation, low-confidence flag) and controller `POST /api/v1/geocoding/addresses/search`; 429 and 503 error codes | `modules/discovery/...`, `GlobalExceptionHandler.java` | T-21..T-24 | G-01..G-08, G-10 pass; geocoder never called on save |
| T-26 | Tests G-01..G-08, G-10, G-20..G-25, G-30, G-31 | tests | T-20..T-25 | All pass, no AWS access needed |

Phase B test command:
```
mvn -B test -Dtest="Geocod*Test,AmazonLocation*Test,AddressSearch*Test,FoodListingNeverGeocodesTest"
```

---

## Phase C – Discovery – DONE (verified by the Product Owner)

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-30 | `DiscoverySearchRepository` with `NamedParameterJdbcTemplate`: distance query, non-spatial query, count query; fixed SQL fragments, bound parameters | `modules/discovery/infrastructure/persistence/DiscoverySearchRepository.java` | T-10 | D-01..D-14 pass on real PostGIS |
| T-31 | `DiscoveryService`: approved Service Consumer check, parameter validation, radius conversion, distance rounding, DTO mapping (no address, no coordinates); `DiscoveryProperties` for `discovery.*`; tests also cover G-09 (a search never calls the geocoder) | `modules/discovery/application/service/DiscoveryService.java`, DTOs, properties class | T-30, T-22 | A-01..A-08, A-10, P-01, G-09 pass |
| T-32 | `DiscoveryController` `GET /api/v1/discovery/food-listings` | `modules/discovery/infrastructure/web/DiscoveryController.java` | T-31 | Endpoint returns pages as specified |
| T-33 | Retire `GET /api/v1/food-listings` (list) and its service method, leaving detail, `/my`, create, update, publish and withdraw. Update affected tests | `FoodListingController.java`, `FoodListingService.java`, tests | T-32 | A-09 passes; resolves GAP-03-02 |
| T-34 | Query-plan and performance verification (refines test-plan D-15 and D-16; see below). Guarded: aborts before any modification unless `SELECT current_database()` returns exactly `lastplate_test`; fixture cleanup runs in a `finally` block and deletes only rows carrying the test's unique tag | tests, `.kiro/specs/04-food-discovery/performance-evidence.md` | T-30 | EXPLAIN ANALYZE evidence recorded under normal planner settings; index selection judged on that evidence; no fixture rows left behind, including after a failure |

### T-34 – PostGIS query-plan and performance verification (detail)

Purpose: show that the distance query performs acceptably and that the GiST index `idx_food_listings_location` is genuinely usable, without relying on a planner override as the only proof.

Setup (real PostgreSQL/PostGIS; every step below runs only after the database guard passes):

**Safeguard 1 – database guard (runs first, before any insert, update, delete or other modification):**
1. Execute `SELECT current_database()` on the same connection the test will use for all later statements. Require the returned name to equal exactly `lastplate_test`. Any other value (including `lastplate_dev`, a differently named test database, or a name that merely contains "test") aborts the test safely: no fixture insert, no `ANALYZE`, no session setting is executed, nothing is created or deleted, and the test reports why it stopped. The check does not use the datasource URL (a URL can be overridden by `DB_URL` and can contain "test" without being the test database). If the query itself fails, the test also aborts before modifying anything.
   - The abort is a skip with a clear message when the name is wrong, so a normal run is never silently green against the wrong database. A wrong-database abort is reported to the Product Owner, not hidden.
   - The guard is unit-tested separately without touching data: a test feeds it the names `lastplate_test` (passes), `lastplate_dev`, `lastplate_test_old`, `test` and an empty result (all abort) and asserts that the fixture is never invoked.

**Safeguard 2 – fixture isolation and guaranteed cleanup:**
2. Generate one unique fixture tag per test run, for example `perf-<UUID>`. Everything the test creates carries this tag: the fixture organisations (contact e-mail prefix and name) and every generated listing (for example title or description prefix, or a tag column value recorded in a temporary list of ids). Clean-up deletes only rows that carry this exact tag. It never uses a table-wide delete, `TRUNCATE`, or a pattern that could match other data.
3. Cleanup runs in a `finally` block that wraps everything from the first fixture insert onward (fixture setup, `ANALYZE`, every `EXPLAIN (ANALYZE, BUFFERS)`, the `enable_seqscan` diagnostic, the catalog checks and all assertions). It therefore executes whether any of those steps succeeds, throws or fails an assertion.
   - The guard in step 1 sits before the `try`, so a wrong database never reaches the cleanup code either (nothing was created, nothing is deleted).
   - Cleanup runs in its own transaction, deletes in foreign-key order (listings, then organisations), and is itself guarded: if one cleanup statement fails, the remaining statements still run and the failure is reported as a separate, visible error that includes the tag so the leftover rows can be removed by hand. A cleanup failure never hides the original test failure; both are reported.
   - Any session-level planner setting changed by the diagnostic is scoped with `SET LOCAL` inside its own transaction, so nothing leaks to other connections or tests.
   - After cleanup the test counts rows still carrying the tag and fails if any remain.
4. Create the fixture organisations, then generate about 10,000 listings with SQL (`generate_series`, a batch insert), each carrying the tag. Spread positions across South Africa. Mix statuses, categories and delivery arrangements, leave a share with `NULL` location, and include listings past their deadline.
5. Run `ANALYZE food_listings` so planner statistics reflect the generated data. (This statement only refreshes statistics and does not change data. It runs only after the database guard has passed.)

Primary evidence – normal planner settings (no `enable_*` overrides):
6. Run `EXPLAIN (ANALYZE, BUFFERS)` on the exact SQL the repository executes (taken from the repository, not retyped), for each case below, and record for each: the plan nodes, whether `idx_food_listings_location` is chosen, rows estimated vs actual, buffers, planning time and execution time.
   - selective radius (5 km) around a dense area
   - default radius (25 km)
   - broad radius (100 km)
   - selective radius combined with a category filter
   - non-spatial browse (no origin), for comparison
7. Judge index selection on these results:
   - Selective cases (5 km, and 5 km with a category filter): the planner is expected to choose the GiST index naturally. If it does not, I stop, investigate (statistics, data distribution, query form) and report. I do not change the query or settings silently.
   - Broad cases (100 km, possibly 25 km): a sequential scan can be the correct plan when a large share of rows matches. That is recorded and explained, not treated as a failure.
   - The measured execution time is recorded against the NFR-04-02 target of 300 ms. The test does not assert a tight timing bound (it would be flaky and hardware-dependent). It only fails on a generous sanity bound of 2 seconds for the selective cases.

Separate availability check (does not depend on the planner's choice):
8. Verify from the catalogs that the index exists, is a GiST index on `location`, and is valid and ready (`pg_index.indisvalid` and `indisready` both true). This proves the index is available even where the planner prefers another plan.

Supporting diagnostic only:
9. For the cases in step 6, repeat the plan inside a transaction with `SET LOCAL enable_seqscan = off` and record whether the GiST index can be used. This is labelled "supporting evidence" in the results. It cannot satisfy the index-selection criterion by itself, and a pass here with a failing or unexplained natural plan is reported as a finding, not a pass.

Correctness alongside performance:
10. Assert that the generated-data result set for each case is identical with and without the planner override (same ids, same order), so the diagnostic cannot hide a wrong query.

Evidence:
11. The test prints the plans and timings. I record them in `.kiro/specs/04-food-discovery/performance-evidence.md` from the output you send me, with the PostgreSQL and PostGIS versions, the row counts, and the date. Nothing is invented.
12. Production-size behaviour is a separate release check (R-10).

Expected outcome of the safeguards: running the test against any database other than `lastplate_test` changes nothing, and running it against `lastplate_test` leaves no rows behind even when a step fails midway.

Phase C test command:
```
set JAVA_HOME=C:\Program Files\Java\jdk-21
mvn -B test -Dtest="Discovery*Test,FoodListing*Test"
mvn -B test
```
The second command runs the full backend suite, including the Phase 1 concurrency tests. For T-34 please send the full printed plan output, not only the `Tests run:` line.

---

## Phase D – Frontend (no new libraries) – DONE (verified by the Product Owner)

Implementation notes (where the delivered code goes beyond or differs from the task wording):
- T-40: `geocodingService.ts`, `discoveryService.ts` and the types `geocoding.ts` and `discovery.ts` were added; `getAvailable` (the retired general browse call) was removed from `foodListingService.ts`. `locationConfirmed`, `latitude` and `longitude` were added to the listing types.
- T-41: `AttributionNotice` component. A shared `AddressPicker` component (type an address, press "Find address", pick a candidate) was also added; the listing form and the browse page both use it, so the attribution notice and the one-lookup-per-click rule live in one place.
- T-42: the listing form was extracted into `ListingForm` (used by the create page) with the address picker added.
- **Addition needed by FR-04-09 (flagged for review):** there was no listing edit screen, but the approved requirement says a provider confirms the location of an existing listing "by editing the listing". A new `EditFoodListingPage` (route `donations/:id/edit`, reusing `ListingForm`) was therefore added, and the dashboard links to it for DRAFT and AVAILABLE listings. The backend never returns the exact address, not even to the owner, so the edit form requires the address to be typed again. Editing an AVAILABLE listing is allowed by the backend today (see GAP-03-01).
- T-43: the "Location not confirmed" badge, the disabled Publish button with its reason, and a "Confirm location" action were added to `MyListingsPage`; publish and withdraw errors are now shown.
- T-44: the browse page now uses `GET /api/v1/discovery/food-listings` through `discoveryService`, with use-my-location, typed origin, radius, category, delivery, collect-before, distance display, paging, and loading, empty and error states.
- T-45: tests were written for U-01 to U-11 (list below). They have not been run.

| ID | Task | Files (expected) | Depends | Expected outcome |
|---|---|---|---|---|
| T-40 | `geocodingService.ts`, `discoveryService.ts`, types (including `locationConfirmed` on the listing type); remove the `getAvailable` call of the retired endpoint | `frontend/src/services/api/*`, `frontend/src/types/*` | T-25, T-32 | Typed API layer |
| T-41 | Attribution notice component (link to the AWS data-attribution page) | `frontend/src/components/common/` | none | U-10 |
| T-42 | Listing form: "Find address", candidate list, low-confidence warning, confirmed state, unavailable message | listing feature components | T-40, T-41 | U-01..U-03 |
| T-43 | Provider dashboard: "Location not confirmed" badge, Publish disabled with reason | listing feature components | T-13, T-40 | U-04 |
| T-44 | Browse page: use my location, typed origin with candidate picker, radius, category, delivery, collect-before, `distanceKm`, loading, empty and error states | `frontend/src/features/discovery/BrowseFoodPage.tsx` | T-40, T-41 | U-05..U-09, U-11 |
| T-45 | Frontend tests U-01..U-11 | `*.test.tsx` | T-42..T-44 | All pass |

Phase D test commands (CMD, working directory `d:\Hackathon\Kiroween-2026\last-plate\last-plate\frontend`):
```
npm test
npm run build
```
`npm test` runs `vitest run`. `npm run build` runs `tsc` (strict, with `noUnusedLocals`) and so also checks the types of the new files and tests.

---

## Phase E – Documentation and release items – DONE (documents not yet formally reviewed)

Implementation notes:
- T-50: the README now documents PostGIS as a prerequisite (and V008), the backend environment variables (including `GEOCODING_PROVIDER` and `GEOCODING_AWS_REGION`), address search and discovery, the in-memory rate-limit limitation and the single-instance constraint, the Amazon Location data-source notice, and a "not yet release-ready" status line.
- T-51: new `docs/DISCOVERY_AND_GEOCODING_SETUP.md` (setup, IAM policy, limits, privacy, tests) and a PostGIS comment in `application.yml`. The backend has no `.env.example`, so backend variables are documented in the README. The `docs/` file is an addition beyond the four approved documents.
- T-52: the acceptance checklist in `requirements.md` section 7 now uses `[x]` verified, `[~]` partly verified and `[ ]` not verified, each with its evidence. The criteria text is unchanged. New file `release-status.md` lists every open release item. The status footers of `design.md` and `test-plan.md` were not edited (they are approved documents) and are listed as stale in `release-status.md`.
- T-53: the project has no separate help or terms page, so the Amazon Location notice with its link was added as a footer in `AppLayout` (every page), with `AppLayout.test.tsx`.

| ID | Task | Expected outcome |
|---|---|---|
| T-50 | README: new environment variables (`GEOCODING_PROVIDER`, `GEOCODING_AWS_REGION`), PostGIS prerequisite, the in-memory rate-limit limitation and the one-instance constraint, and the attribution notice | Documentation matches behaviour |
| T-51 | Update `application*.yml` comments and `docs/` setup notes; add backend environment variable documentation (the backend has no `.env.example`) | Consistent |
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
| R-10 | After the first production-like data load, re-run the T-34 `EXPLAIN (ANALYZE, BUFFERS)` check on the production-sized database (RDS) and confirm the plan and timing, because planner choices depend on data size. **OPEN.** The local evidence (about 10,000 fixture listings, local PostgreSQL) is recorded in `performance-evidence.md` and does not replace this check | Product Owner runs; Kiro supplies the SQL |
| R-11 | Decide FR-04-07: add `distanceKm` to the listing detail response, or amend the requirement. Not covered by any approved task | Product Owner decision, then a task |
| R-12 | Decide who may read `GET /api/v1/food-listings/{id}` (it currently returns any listing in any status to any authenticated user) | Product Owner decision, then a task |
| R-13 | Send `backend/target/discovery-query-plans.txt` so the T-34 plan evidence can be recorded in `performance-evidence.md`. **DONE:** the Product Owner reviewed it and reported the results, which are recorded in `performance-evidence.md` (Kiro has not seen the raw plan text) | Done |
| R-14 | Confirm V008 on `lastplate_dev` and on production-shaped data | Product Owner |
| R-15 | Decide whether to write the missing tests: P-03 (no addresses or coordinates in logs), HTTP 429 and 503 from the address-search endpoint, and a privacy test for the listing detail response | Product Owner decision, then a task |
| R-16 | Review `release-status.md` open items 17 to 24 (GAP-03-01, address re-entry on edit, edit page addition, default database password in config, README user mismatch, stale spec footers, extra docs file, `pom.xml` review) | Product Owner |

---

## Separate tracked item (not part of this task list)

- **GAP-03-01** Spec 03 DRAFT-only editing discrepancy: `.kiro/specs/03-food-listing-management/gaps.md`. Needs a Product Owner decision, then its own task and tests.

---

## What I need from you to start Phase C

1. Approve this revised task list (or tell me what to change).

*Status: Phases 0, A and B complete. Phase C is next and starts only after your approval of this revision.*
