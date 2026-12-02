# Specification 04 – Query Plan and Performance Evidence (T-34)

**Recorded:** 1 December 2026
**Source:** results of `DiscoveryQueryPlanTest`, reviewed by the Product Owner from `backend/target/discovery-query-plans.txt` and reported to Kiro. Kiro did not run the test and has not seen the raw plan text. Only the facts the Product Owner reported are recorded below. Nothing has been added or estimated.

## Scope and limits of this evidence

- Local PostgreSQL with PostGIS, database `lastplate_test`. The PostgreSQL and PostGIS version strings from the report were not supplied to Kiro. (The Product Owner earlier confirmed PostGIS 3.7 in this database.)
- About 10,000 generated fixture listings, created for the test and removed afterwards, with the planner statistics refreshed by `ANALYZE` before the plans were taken.
- Normal planner settings were used for the primary evidence (no `enable_*` overrides).
- **This is not production evidence.** Planner choices and timings depend on data size, hardware, caching and configuration. Production-sized behaviour on Amazon RDS is not verified and stays open as release item **R-10**.

## Test outcome

| Item | Result |
|---|---|
| Test outcome | Passed; part of the backend suite of 189 tests, 0 failures, 0 errors, 0 skipped (BUILD SUCCESS) |
| Findings reported by the test | `FINDINGS: none` |
| Database guard | The test ran (it was not skipped), so the connected database name was exactly `lastplate_test` |
| GiST index `idx_food_listings_location` | Present, valid and ready (catalog check) |

## Primary evidence: normal planner settings

| Case | Natural GiST index use | Execution time |
|---|---|---|
| Selective: 5 km radius | Confirmed | 0.419 ms |
| Default: 25 km radius | Confirmed | 8.576 ms |
| Broad: 100 km radius | Confirmed | 19.219 ms |
| Selective: 5 km radius + category filter | Confirmed | 0.525 ms |
| Non-spatial browse (no origin), for comparison | Not applicable. It used the collection-deadline index | 6.935 ms |

All spatial cases ran far below the 300 ms target in requirement NFR-04-02 and the 2-second sanity limit in task T-34.

## Not reported

These were produced by the test (the supporting `enable_seqscan = off` runs, rows estimated against actual, buffer counts, planning times, and the same-ids-with-and-without-override check, which the test asserts and which passed). The Product Owner did not give Kiro their values, so none are recorded here. The full plan text remains in `backend/target/discovery-query-plans.txt` (a build artefact, which is regenerated on each run).

## What this evidence does and does not show

- It shows that on about 10,000 listings, on a local database, the planner chooses the GiST index on its own for the selective, default and broad radius searches and for the selective search with a category filter, and that the queries are fast.
- It does not show behaviour on production-sized data or on Amazon RDS, under concurrent load, or with a cold cache.
- It does not test the effect of a pooled connection reusing a prepared plan over many executions (the test examines one plan per case, after a warm-up run). That remains an unchecked risk and is part of what R-10 should look at.

## Open follow-up

- **R-10:** re-run the same plan check on the production-sized database after the first production-like data load, and record the result here.
