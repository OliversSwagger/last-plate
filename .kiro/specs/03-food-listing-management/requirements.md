# Specification 03 – Food Listing Management
## requirements.md

**Status:** Approved
**Priority:** P0
**Depends on:** Spec 02 (Organisation Management – complete)

---

## 1. Functional Requirements

### FR-03-01: Create a food listing
- Approved Service Provider users can create food donation listings
- Required fields: title, food category, quantity available, unit of measurement, collection deadline, contact/collection location (city, address)
- Optional fields: description, preparation date, use-by date, storage requirements, allergens, delivery arrangement (COLLECTION / FREE_DELIVERY / PAID_DELIVERY), delivery fee (required when PAID_DELIVERY)
- A listing starts in DRAFT status; publishing moves it to AVAILABLE
- The listing records the exact collection address (exposed only after donation request approval) and an approximate location (city/suburb) for public discovery

### FR-03-02: Publish, edit and withdraw
- A DRAFT listing can be published → AVAILABLE
- An AVAILABLE listing with no approved requests can be withdrawn → WITHDRAWN
- An AVAILABLE listing with approved requests cannot be withdrawn without first cancelling those requests (enforced server-side)
- Description, preparation/use-by dates, storage, allergens, and delivery details can be edited while DRAFT or AVAILABLE
- Quantity, title, category, and collection deadline can be edited only while DRAFT

### FR-03-03: Listing expiry
- Listings whose collection deadline has passed are treated as EXPIRED; they are excluded from discovery and cannot be requested
- The backend enforces this on every request and discovery query

### FR-03-04: Service Provider listing dashboard
- Authenticated Service Provider users see their own organisation's listings
- Dashboard shows status, quantity available vs reserved, incoming request count

### FR-03-05: Listing detail
- Any authenticated user can retrieve a listing by ID
- Exact collection address is NOT included in the public response; it is included only in the approved-request context (Spec 05)

### FR-03-06: Food categories
- Supported categories (enum): PREPARED_MEALS, FRESH_PRODUCE, BAKERY, DAIRY, MEAT_AND_FISH, DRY_GOODS, BEVERAGES, OTHER

### FR-03-07: Permission enforcement
- Only APPROVED SERVICE_PROVIDER organisations can create/publish listings
- Other roles or unapproved organisations receive 403

---

## 2. Acceptance Criteria

- [ ] Approved Service Provider can create, publish, edit and withdraw listings
- [ ] Required fields are validated; invalid requests return 400
- [ ] Listing is excluded from discovery after deadline passes
- [ ] Exact address is never returned in public listing responses
- [ ] Service Consumer cannot create listings (403)
- [ ] Unapproved organisation cannot create listings (403)
- [ ] Listing dashboard shows correct status and quantities

---

*Status: Approved — proceeding to implementation.*
