# Specification 04 – Food Discovery: Release Status

**Written:** 1 December 2026 (Phase E)
**Overall status: NOT RELEASE-READY.** The feature is implemented and its automated tests pass, but real-world checks, a cost decision, two requirement and privacy gaps, and several release actions are still open. Nothing in this file should be read as a release approval.

How to read the status words used here:
- **Implemented** – the code exists.
- **Tested** – automated tests exist for it.
- **Verified** – the Product Owner reported the relevant results, or confirmed a manual check. I have not seen per-test output; "verified" rests on the aggregate results the Product Owner reported.

Reported results (latest run): backend suite 189 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS; frontend 61 tests across 10 files and `npm run build` succeeding. This run includes the Phase E footer and `AppLayout.test.tsx`.

---

## 1. Status by area

| Area | Implemented | Automated tests | Verified |
|---|---|---|---|
| Listing coordinates, V008 migration (Phase A) | Yes | Yes (M, L, F tests) | Yes, on `lastplate_test`. `lastplate_dev` and production-shaped data not confirmed |
| Geocoding port, Amazon adapter, rate limiter, address-search endpoint (Phase B) | Yes | Yes (stubbed client, no AWS) | Automated only. Never run against real Amazon Location |
| Discovery query, service, endpoint, old browse endpoint retired (Phase C, T-30 to T-33) | Yes | Yes (D, A, P-01, G-09 tests) | Yes (suite result) |
| Query plan and performance test (T-34) | Yes | Yes (`DiscoveryQueryPlanTest`, ran, not skipped, passed) | Yes. Evidence reviewed by the Product Owner and recorded in `performance-evidence.md`: `FINDINGS: none`, natural GiST use for all four spatial cases, 0.4 to 19.2 ms. **Local database with about 10,000 fixture rows only; production RDS check R-10 is open** |
| Frontend (Phase D, T-40 to T-45) | Yes | Yes (61 tests, 10 files) | Yes (tests and build) |
| Phase E documentation (T-50, T-51, T-52) | Yes | n/a | Written; not yet formally reviewed by the Product Owner |
| Footer attribution notice (T-53) | Yes | Yes (`AppLayout.test.tsx`) | Yes (inside the 61 reported frontend tests) |

---

## 2. Open items that block a release claim

These are unresolved. Until each is closed or explicitly accepted by the Product Owner, Spec 04 must not be described as release-ready.

### Requirement and privacy gaps

1. **FR-04-07 is not implemented.** The requirement says the listing detail response includes `distanceKm` when the consumer supplies a search origin. No task in the approved list covered it, so the detail endpoint and detail page do not show a distance. Needs a Product Owner decision: add optional `lat` and `lon` to the detail request and return a rounded distance, or amend the requirement.
2. **Listing-detail privacy concern (existing behaviour, not changed).** `GET /api/v1/food-listings/{id}` returns a listing to any authenticated user, whatever the listing's status (draft, withdrawn, expired) and whoever owns it, including users whose organisation is not approved. The response has no exact address and no coordinates (the type has no such fields), but a provider's unpublished drafts are readable by id. No test checks this endpoint's privacy. Needs a decision on who may read which listings.
3. **Residual location-privacy risk (accepted in design, to be reviewed before release).** An approved consumer who repeats searches from many places could narrow down a listing's position. Whole-kilometre rounding and consumer-only access reduce it; there is no per-consumer discovery limit and no detection (release item R-9).

### Evidence

4. **Local plan evidence is recorded; production-size evidence is not (R-10 open).** The T-34 results are in `performance-evidence.md`: the GiST index is valid and ready and was chosen naturally for the 5, 25 and 100 km searches and the 5 km plus category search (0.419, 8.576, 19.219 and 0.525 ms); the non-spatial browse used the collection-deadline index (6.935 ms). These are from local PostgreSQL with about 10,000 fixture listings. Planner choices depend on data size, so the same check must be repeated on production-sized data on Amazon RDS. Also unchecked: whether a pooled connection that reuses a prepared plan over many executions keeps using the index. I have not seen the raw plan text; the evidence file records only what the Product Owner reported.

### Real-world and cost items

5. **No real Amazon Location test has been done.** Smoke tests S-01 to S-09 (real South African addresses including a rural and an informal one, low-confidence behaviour, outage behaviour, billing view, attribution, rate limit) are all open (R-8). Geocoding accuracy for informal and rural addresses is unknown.
6. **Stored pricing is undecided (R-3).** Listing lookups are billed at the "Stored" rate. The exact rate has not been verified, and no free allowance is assumed to cover it. The cost item must be resolved or explicitly accepted before production use.
7. **Attribution notice needs the Product Owner's confirmation (R-1, R-2).** The notice and link are now beside the address form, beside the search-near field, in the page footer, in the README and in the setup notes. The project has no separate help or terms page. The Product Owner must confirm this meets the AWS requirement, including Section 82 of the AWS Service Terms.

### AWS and deployment actions (manual)

8. **R-4** Create an AWS Budget alert for Amazon Location Service.
9. **R-5** Create the production IAM policy (`geo-places:Geocode` on `arn:aws:geo-places:eu-west-1::provider/default`) on the backend instance role only.
10. **R-6** Limit the backend to one instance (App Runner maximum instance count 1), because the address-search rate limit is in memory.
11. **R-7** Confirm PostGIS exists on the production RDS database before V008 is deployed.
12. **V008 on `lastplate_dev`** has not been confirmed as applied, and has not been tried on production-shaped data.

### Tests that are specified but do not exist

13. **P-03** (no addresses or coordinates in logs): not written. The code is written to avoid it, but it is unverified.
14. **HTTP-level tests for 429 and 503** from the address-search endpoint: not written. The limiter, the outage handling and the exception handler are tested separately, not through the endpoint.
15. **Privacy test for the listing detail response:** not written (see item 2).
16. **Scale of the performance check.** T-34 uses about 10,000 generated listings. Behaviour at production size is only checked by the later release item R-10 (see item 4).

### Other items found while documenting

17. **Spec 03 gap GAP-03-01 (open):** the requirement says title, category, quantity and deadline are editable only while DRAFT; the code allows editing any field, including on AVAILABLE listings. Recorded in `.kiro/specs/03-food-listing-management/gaps.md`.
18. **The exact address is never returned, even to its owner.** The edit form therefore requires the address to be typed again, and an unconfirmed change removes the saved location. A real fix needs a backend change.
19. **The edit page was added beyond the task wording** (needed by FR-04-09). It needs the Product Owner's review.
20. **Committed default database password. ADDRESSED, NOT YET VERIFIED.** `application.yml`, `application-local.yml` and `application-local.example.yml` no longer have a password default (`${DB_PASSWORD}`, required). The test profile moved to `backend/src/test/resources/application-test.yml` and uses `${TEST_DB_PASSWORD}` (required). The change is written; the Product Owner has not run the application or tests with it yet.
21. **README setup inconsistency. ADDRESSED, NOT YET VERIFIED.** The README now creates `lastplate_user`, the user the backend and tests use, and separates the development and test commands.
22. **Stale status lines.** The status footers of `design.md` and `test-plan.md` still say "Implementation is blocked until `tasks.md` is approved". They are approved specifications, so I left them alone. Test-plan D-15 still says `enable_seqscan=off`; T-34 is stricter (natural plan first).
23. **New file under `docs/`:** `DISCOVERY_AND_GEOCODING_SETUP.md`. The structure steering lists four approved documents there; this is an additional setup note.
24. **`pom.xml` review.** The change (BOM 2.59.15 and `geoplaces` only) has not been formally reviewed by the Product Owner.
25. **Wider project items are outside this file:** the SES adapter, hosting choice and deployment plan, the 14-step end-to-end acceptance check, demo accounts and video, and the other release criteria are tracked in `.kiro/HANDOFF.md` and `docs/SESSION_HANDOFF.md` and were not assessed here.

---

## 3. Recommended final verification steps

1. Decide items 1 and 2 (detail distance, detail visibility).
2. Confirm V008 on `lastplate_dev` (`SELECT version FROM flyway_schema_history ORDER BY installed_rank DESC LIMIT 3;` and `\d food_listings`).
3. Verify the Stored price (R-3), then decide whether to accept it.
4. Set up IAM and a budget alert, enable `GEOCODING_PROVIDER=amazon-location` in a non-production environment, and run smoke tests S-01 to S-09 with real addresses.
5. Review the attribution notice and the privacy risk (R-1, R-2, R-9).
6. Re-run the plan check on production-sized data (R-10) after deployment and record it in `performance-evidence.md`.
7. Only then update the acceptance checklist in `requirements.md` section 7 (approval needed, since it is an approved document) and decide on a release claim.

Already done: the full backend suite, the frontend tests and build were re-run after the Phase E footer was added (189 and 61 tests passing, build succeeding), and the T-34 plan evidence has been recorded.
