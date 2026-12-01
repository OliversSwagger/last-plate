# Specification 07 – Administration and Reporting
## requirements.md

**Status:** Approved by Product Owner for direct implementation (design.md and tasks.md not produced)
**Priority:** P0 trust and safety; P1 impact reporting
**Depends on:** Specs 02, 05, 06 (complete)

Organisation approval, rejection, more-info, suspension and reactivation with an audit log were delivered in Spec 02 and are not repeated here.

## Functional Requirements

### FR-07-01: Incident reports (P0)
- Any authenticated organisation member can submit a report: target type (LISTING, REQUEST, HANDOVER, ORGANISATION, OTHER), target id (required unless OTHER), subject, description
- Reporters can list their own reports
- Reports start OPEN

### FR-07-02: Administrator review (P0)
- Administrators list reports (filter by status), view one, mark UNDER_REVIEW, RESOLVED or DISMISSED with a note
- Transitions: OPEN → UNDER_REVIEW; OPEN or UNDER_REVIEW → RESOLVED or DISMISSED; terminal states are final
- Backend enforces the administrator check on every operation

### FR-07-03: Discrepancy visibility (P0)
- Administrators can list handovers flagged DISCREPANCY

### FR-07-04: Audit trail (P0)
- Report submission and every administrator decision on a report is recorded (actor, action, target, detail, timestamp)
- Administrators can page through audit events; the application never updates or deletes them

### FR-07-05: Impact reporting (P0 totals)
- Authenticated users can view platform totals: listings, requests, approved requests, completed handovers, handovers with discrepancy, approved providers, approved consumers
- Quantity handed over is reported per recorded unit of measurement. Units are never summed together and no meal estimates are produced

## Out of scope
- Time-based and category breakdowns, charts (P1)
- Audit of permission-denied events (recommended follow-up)
- Email notifications (Spec 08)
