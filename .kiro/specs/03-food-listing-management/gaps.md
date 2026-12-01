# Specification 03 – Known Implementation Gaps

Recorded 1 December 2026 (Product Owner decision D13 in Spec 04). These gaps are tracked here so they do not block Specification 04 and are not forgotten. Nothing here is fixed yet.

## GAP-03-01: Edit restrictions differ between the requirements and the code

**Requirement (`requirements.md` FR-03-02):**
- Description, preparation and use-by dates, storage, allergens and delivery details can be edited while DRAFT or AVAILABLE.
- Quantity, title, category and collection deadline can be edited **only while DRAFT**.

**Current implementation:**
- `FoodListingService.updateListing` applies all fields at any listing status (DRAFT, AVAILABLE, FULLY_RESERVED, WITHDRAWN, EXPIRED). There is no status check and no field-level restriction.
- Since Phase 1 (concurrency work), `FoodListing.updateDetails` refuses a quantity below the reserved quantity and keeps `AVAILABLE`/`FULLY_RESERVED` consistent. That protects quantity integrity but does not implement the DRAFT-only rule.
- Evidence: `backend/src/main/java/za/co/y2ih/lastplate/modules/foodlisting/application/service/FoodListingService.java` (`updateListing`), `.../domain/model/FoodListing.java` (`updateDetails`).

**Impact:**
- A provider can change the title, category, quantity or deadline of an AVAILABLE listing after consumers have already requested or been approved for it. Consumers could rely on details that then change.
- Editing WITHDRAWN or EXPIRED listings is possible.

**Options (Product Owner to decide):**
1. Align the code to the requirement: reject edits of title, category, quantity and deadline unless DRAFT; reject edits of any field on WITHDRAWN or EXPIRED listings. Add tests.
2. Change the requirement to match the code, adding a rule such as "no change to quantity below the reserved quantity" and listing which edits notify consumers with pending or approved requests.
3. Hybrid: allow quantity increases on AVAILABLE listings (never below reserved) and keep the other fields DRAFT-only.

**Recommendation:** option 3 or 1 before release. The current behaviour is the riskiest for trust between organisations.

**Status:** OPEN. Not part of Spec 04. Needs a Product Owner decision, then a small task with tests.

## GAP-03-02: Public browse endpoint access (resolved by Spec 04)

`GET /api/v1/food-listings` (general browse) is callable by any authenticated user. Spec 04 decision D4 retires it in favour of consumer-only discovery. Mark resolved when Spec 04 task T-16 is verified.

## GAP-03-03: Acceptance checklist and tests

`requirements.md` acceptance criteria are all unticked, and no automated tests existed for listing creation, publishing, edit or exact-address privacy at the time of the hand-off. Phase 1 added tests for the quantity edit rules and listing concurrency only. The checklist is updated in the documentation phase against test evidence.
