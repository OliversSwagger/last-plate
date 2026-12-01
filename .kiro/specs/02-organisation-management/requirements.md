# Specification 02 – Organisation Management
## requirements.md

**Status:** Approved  
**Priority:** P0  
**Depends on:** Spec 00 (complete)

---

## 1. Scope Note – Authentication Prerequisite

The approved TIP lists Spec 01 (Authentication and Security) as a prerequisite for Spec 02. The Product Owner has directed that Organisation Management be delivered now. This specification therefore includes the minimum authentication scaffolding required to protect the organisation endpoints:

- Spring Security JWT validation filter (validates Cognito-issued tokens)
- Application `User` entity (Cognito identity reference + profile)
- User resolution from JWT on each request

Full Cognito user pool configuration (registration UI, email verification, password reset) is included in this specification's frontend scope. The backend security infrastructure is integrated here rather than deferred.

---

## 2. Functional Requirements

### FR-02-01: User registration and authentication

- Users register through Amazon Cognito (email + password)
- Cognito sends a verification email; user must verify before logging in
- Authenticated users receive a JWT from Cognito
- The backend validates the JWT signature on every protected request
- On first authenticated request, the backend creates an application User record linked to the Cognito identity
- Users can log out (token cleared client-side)

### FR-02-02: Organisation registration

- An authenticated user can register a new organisation
- Required fields: organisation name, description, platform role (Service Provider or Service Consumer), contact email, contact phone, physical address, city, country
- An organisation must have exactly one platform role
- The registering user becomes the first member of the organisation with full permissions
- An organisation starts in PENDING_VERIFICATION status
- A user may only be associated with one organisation

### FR-02-03: Organisation profile

- Authenticated organisation members can view their organisation profile
- The organisation's approval status is visible
- Contact details and description can be updated while the organisation is in PENDING_VERIFICATION or APPROVED status
- Platform role cannot be changed after registration

### FR-02-04: Organisation verification submission

- After registering, the user submits verification information
- Required verification fields: organisation type/category, registration number (if registered entity), primary contact name, description of activities
- An optional document upload field (S3) is out of scope for this specification – documents will be supported in a later specification
- Submitting verification information moves the organisation to PENDING_REVIEW status

### FR-02-05: Administrator approval workflow

- Platform administrators can list all organisations filtered by status
- Administrators can view the full organisation profile and verification submission
- Administrators can:
  - **Approve** an organisation (status → APPROVED)
  - **Reject** an organisation with a reason (status → REJECTED)
  - **Request more information** with a note (status → MORE_INFO_REQUIRED)
  - **Suspend** an approved organisation with a reason (status → SUSPENDED)
  - **Reactivate** a suspended organisation (status → APPROVED)
- Each decision is recorded in an audit log with actor, action, reason and timestamp

### FR-02-06: Organisation approval enforcement

- Only APPROVED organisations may perform donation operations (food listing, discovery, requests)
- PENDING_VERIFICATION, PENDING_REVIEW, REJECTED, MORE_INFO_REQUIRED and SUSPENDED organisations are blocked from donation operations
- The backend enforces this — the frontend may reflect it but is not the authority
- If a user has no organisation association, donation operations are also blocked

### FR-02-07: Organisation membership display

- An authenticated user can see which organisation they belong to and its current status
- The dashboard shows a clear status message (e.g. "Awaiting verification", "Approved", "Suspended")

---

## 3. Non-Functional Requirements

### NFR-02-01: Security
- All organisation endpoints except registration and login are protected by JWT validation
- Organisation membership and approval status are checked server-side on every protected operation
- No organisation data from another organisation is exposed to a user

### NFR-02-02: Validation
- All registration and update inputs validated with Bean Validation on the backend
- Frontend provides UX-level validation; backend is the authority

### NFR-02-03: Audit
- All administrator approval decisions recorded in `organisation_audit_log` table

### NFR-02-04: No hardcoded secrets
- Cognito configuration (user pool ID, client ID, region) via environment variables only

---

## 4. Organisation Status State Machine

```
PENDING_VERIFICATION
        │ (user submits verification info)
        ▼
PENDING_REVIEW
        │
   ┌────┴─────────────┐
   ▼                   ▼
APPROVED         MORE_INFO_REQUIRED
   │                   │ (user resubmits)
   │                   ▼
   │            PENDING_REVIEW
   │
   ├──(admin suspends)──► SUSPENDED
   │                           │ (admin reactivates)
   └───────────────────────────┘
   
REJECTED (terminal for this registration)
```

---

## 5. Out of Scope for This Specification

- Document/file uploads to S3 (deferred to later spec)
- Multiple users per organisation and invitation workflow (deferred to later spec – PRD Spec 02 membership)
- Food listing, discovery, donation request operations (Specs 03–05)
- Password recovery UI (Cognito hosted UI handles this)
- Multi-factor authentication

---

## 6. Acceptance Criteria

- [ ] A new user can register via Cognito and verify their email
- [ ] An authenticated user can register an organisation with either platform role
- [ ] An organisation starts in PENDING_VERIFICATION status
- [ ] A user can submit verification information, moving status to PENDING_REVIEW
- [ ] An administrator can approve, reject, or request more information
- [ ] An approved organisation member can access the organisation dashboard
- [ ] A non-approved organisation member is blocked from donation operations with a clear message
- [ ] All administrator decisions are recorded in the audit log
- [ ] Organisation endpoints return 401 without a valid JWT
- [ ] Organisation endpoints return 403 when the user's organisation is not approved (for protected operations)
- [ ] No hardcoded Cognito credentials in committed files

---

*Prepared for Product Owner review. No implementation until approved.*
