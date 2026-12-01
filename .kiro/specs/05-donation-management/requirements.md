# Specification 05 – Donation Requests and Quantity Reservation
## requirements.md

**Status:** Approved
**Priority:** P0
**Depends on:** Spec 03 (Food Listing Management – complete)

---

## 1. Functional Requirements

### FR-05-01: Submit a donation request
- Approved SERVICE_CONSUMER users can submit a request against an AVAILABLE, non-expired food listing
- Required fields: listingId, requestedQuantity, proposed delivery arrangement, notes (optional)
- Requested quantity must be > 0 and ≤ listing's quantityRemaining
- A consumer may not submit a second active request for the same listing
- Request starts in PENDING status

### FR-05-02: Service Provider approves or rejects
- The listing's owning SERVICE_PROVIDER can approve or reject any PENDING request on their listing
- **Approval** atomically: transitions request → APPROVED, reserves quantity on the listing
- If quantityRemaining < requestedQuantity at approval time, the request is rejected with INSUFFICIENT_QUANTITY
- **Rejection**: transitions request → REJECTED, no quantity reserved
- Both operations require a single `@Transactional` boundary with pessimistic locking on the listing row

### FR-05-03: Cancellation
- A SERVICE_CONSUMER can cancel their own PENDING request at any time
- An APPROVED request can be cancelled by the consumer before handover is confirmed
- Cancelling an APPROVED request releases the reserved quantity on the listing
- A SERVICE_PROVIDER cannot cancel a request (they reject instead)

### FR-05-04: Request lifecycle states
```
PENDING → APPROVED → COMPLETED (Spec 06)
        → REJECTED
        → CANCELLED (by consumer)
APPROVED → CANCELLED (by consumer, releases reservation)
```

### FR-05-05: Quantity reservation concurrency
- Approval and reservation must execute in one database transaction
- Use `@Lock(LockModeType.PESSIMISTIC_WRITE)` on the food listing row during approval
- Concurrent approvals that would exceed available quantity must both succeed for the first and fail with 409 for the second

### FR-05-06: Exact address disclosure
- When a request is APPROVED, the response includes the listing's exactAddress
- PENDING, REJECTED and CANCELLED requests never expose the exactAddress

### FR-05-07: Request views
- SERVICE_CONSUMER sees their own requests
- SERVICE_PROVIDER sees incoming requests on their listings
- Both parties see current status

---

## 2. Acceptance Criteria

- [ ] Consumer can submit a request for an available listing
- [ ] Provider can approve; quantity is atomically reserved
- [ ] Provider can reject; no quantity reserved
- [ ] Concurrent approvals cannot over-allocate
- [ ] Consumer can cancel PENDING or APPROVED request
- [ ] Cancelled APPROVED request releases reservation
- [ ] Exact address returned only on APPROVED requests
- [ ] Duplicate active requests from same consumer blocked (409)
- [ ] Unapproved or wrong-role organisations receive 403

---

*Status: Approved — proceeding to implementation.*
