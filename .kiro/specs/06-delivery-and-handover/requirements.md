# Specification 06 – Delivery and Handover
## requirements.md

**Status:** Approved
**Priority:** P0
**Depends on:** Spec 05 (Donation Requests – complete)

---

## 1. Functional Requirements

### FR-06-01: Handover record creation
- When a donation request is APPROVED, a handover record is automatically created
- The handover captures: donation request reference, listing reference, provider organisation, consumer organisation, agreed delivery arrangement, agreed delivery fee (if paid)

### FR-06-02: Provider handover confirmation
- The SERVICE_PROVIDER confirms the handover by recording the actual quantity handed over
- Required fields: actualQuantityHandedOver
- Provider confirmation sets providerConfirmedAt timestamp

### FR-06-03: Consumer handover confirmation
- The SERVICE_CONSUMER confirms receipt
- Required fields: actualQuantityReceived
- Consumer confirmation sets consumerConfirmedAt timestamp

### FR-06-04: Completion
- A handover is COMPLETED when both parties have confirmed
- On completion: the donation request transitions to COMPLETED
- If actualQuantityHandedOver ≠ actualQuantityReceived, the handover is flagged as DISCREPANCY

### FR-06-05: Delivery fee agreement
- If the listing has PAID_DELIVERY, the consumer must explicitly accept the delivery fee before the provider can confirm
- The consumer accepts via a dedicated endpoint; this is recorded with a timestamp
- Once accepted, the fee cannot be changed unilaterally

### FR-06-06: Status states
```
PENDING_PROVIDER_CONFIRMATION
      │ (provider confirms)
      ▼
PENDING_CONSUMER_CONFIRMATION (or PENDING_FEE_ACCEPTANCE if PAID_DELIVERY)
      │ (consumer accepts fee if required, then confirms)
      ▼
COMPLETED  or  DISCREPANCY
```

For PAID_DELIVERY:
```
PENDING_FEE_ACCEPTANCE → (consumer accepts fee) → PENDING_PROVIDER_CONFIRMATION
```

### FR-06-07: Discrepancy reporting
- Either party can flag a quantity discrepancy after both have confirmed
- A discrepancy note is recorded; status moves to DISCREPANCY
- Administrator investigation (Spec 07) handles resolution

### FR-06-08: Permission enforcement
- Only the provider organisation can submit provider confirmation
- Only the consumer organisation can submit consumer confirmation and fee acceptance
- Both can view the handover record for their own requests

---

## 2. Acceptance Criteria

- [ ] Handover record created automatically on request approval
- [ ] Provider can confirm with actual quantity
- [ ] Consumer can confirm with actual quantity received
- [ ] Both confirmations required before COMPLETED status
- [ ] Paid delivery fee must be accepted by consumer before confirmation
- [ ] Quantity discrepancy flagged when provider and consumer quantities differ
- [ ] Donation request transitions to COMPLETED when handover completes
- [ ] Wrong-role organisations receive 403

---

*Status: Approved — proceeding to implementation.*
