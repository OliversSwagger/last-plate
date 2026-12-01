# Specification 02 – Organisation Management
## tasks.md

**Status:** Approved  
**Priority:** P0  
**Depends on:** requirements.md (pending), design.md (pending)

---

## Decisions Required Before Implementation

| Decision | Recommendation | Required before |
|---|---|---|
| Add `spring-boot-starter-oauth2-resource-server` to pom.xml | Yes – it is part of the Spring Security approved stack | Task A1 |
| Add `is_admin` column to `users` table for MVP administrator identity | Yes – simplest approach for MVP | Task A2 |
| Cognito Hosted UI callback URL | `http://localhost:5173/auth/callback` for local dev | Task B1 |
| COGNITO_ISSUER_URI value | `https://cognito-idp.{region}.amazonaws.com/{userPoolId}` | Task A1 |

---

## Task List

---

### Phase A – Backend Security Infrastructure

#### Task A1 – Add OAuth2 resource server dependency and configure JWT validation

**Files to modify:**
- `backend/pom.xml` — add `spring-boot-starter-oauth2-resource-server`
- `backend/src/main/resources/application.yml` — add `spring.security.oauth2.resourceserver.jwt.issuer-uri`
- `backend/src/main/resources/application-local.yml` — add `COGNITO_ISSUER_URI` placeholder
- `backend/src/main/java/.../infrastructure/security/SecurityConfiguration.java` — new file

**SecurityConfiguration** uses lambda DSL:
- Permits `/api/v1/health` publicly
- Requires JWT for all other requests
- Configures `oauth2ResourceServer` with JWT decoder using issuer URI

**Acceptance criteria:**
- `GET /api/v1/health` returns 200 without a token
- Any other endpoint returns 401 without a valid JWT
- Application starts with `COGNITO_ISSUER_URI` set to a valid value (or test profile skips JWT validation)

---

#### Task A2 – Database migration V002: organisation schema

**File to create:**
- `backend/src/main/resources/db/migration/V002__organisation_schema.sql`

Content: all tables from design.md section 1.1 (`users`, `organisations`, `organisation_members`, `organisation_verification`, `organisation_audit_log`) plus PostgreSQL enum types.

**Acceptance criteria:**
- Migration applies cleanly on a fresh database
- All tables and enum types created correctly
- Foreign key constraints present

---

#### Task A3 – User entity and repository

**Files to create:**
- `modules/identity/domain/model/User.java` (JPA entity)
- `modules/identity/infrastructure/persistence/UserRepository.java`

`User` entity fields: `id` (UUID), `cognitoSubject`, `email`, `displayName`, `isAdmin`, `createdAt`, `updatedAt`.

**Acceptance criteria:**
- Entity maps correctly to `users` table
- Repository includes `findByCognitoSubject(String subject)`

---

#### Task A4 – User resolution filter

**Files to create:**
- `infrastructure/security/UserResolutionFilter.java`
- `infrastructure/security/AuthenticatedUserContext.java` (request-scoped holder)

After JWT validation, this filter:
1. Extracts `sub` claim from the JWT
2. Looks up User by `cognitoSubject`; creates one if not found (using `email` from JWT `email` claim)
3. Stores the User in `AuthenticatedUserContext`

**Acceptance criteria:**
- First authenticated request creates a User record
- Subsequent requests reuse the existing User record
- User is accessible from service classes via `AuthenticatedUserContext`

---

### Phase B – Organisation Domain

#### Task B1 – Organisation entities and repositories

**Files to create:**
- `modules/organisation/domain/model/Organisation.java`
- `modules/organisation/domain/model/OrganisationMember.java`
- `modules/organisation/domain/model/OrganisationVerification.java`
- `modules/organisation/domain/model/OrganisationAuditLog.java`
- `modules/organisation/domain/model/PlatformRole.java` (enum)
- `modules/organisation/domain/model/OrganisationStatus.java` (enum)
- `modules/organisation/infrastructure/persistence/OrganisationRepository.java`
- `modules/organisation/infrastructure/persistence/OrganisationMemberRepository.java`
- `modules/organisation/infrastructure/persistence/OrganisationVerificationRepository.java`
- `modules/organisation/infrastructure/persistence/OrganisationAuditLogRepository.java`

**Acceptance criteria:**
- Entities map correctly to tables
- Status transitions use the `OrganisationStatus` enum
- `OrganisationMemberRepository` includes `findByUserId(UUID userId)`

---

#### Task B2 – Organisation DTOs

**Files to create** (all in `modules/organisation/infrastructure/web/dto/`):
- `RegisterOrganisationRequest.java` — `@NotBlank` on name, `@NotNull` on platformRole
- `SubmitVerificationRequest.java` — `@NotBlank` on primaryContactName, activitiesDescription
- `UpdateOrganisationRequest.java` — optional update fields (name, description, contact details)
- `OrganisationResponse.java` — full response with status
- `OrganisationSummaryResponse.java` — id, name, role, status (for admin list)
- `AdminDecisionRequest.java` — optional reason field

---

#### Task B3 – OrganisationService

**File to create:** `modules/organisation/application/service/OrganisationService.java`

Methods:
- `registerOrganisation(User user, RegisterOrganisationRequest request)` — creates org + member; throws if user already has an org
- `getMyOrganisation(User user)` — returns org for current user; throws `OrganisationNotFoundException` if none
- `updateOrganisation(User user, UpdateOrganisationRequest request)` — updates allowed fields
- `submitVerification(User user, SubmitVerificationRequest request)` — creates/updates verification; transitions status to PENDING_REVIEW

**Acceptance criteria:**
- A user cannot register a second organisation
- Status transitions are enforced (can only submit verification from PENDING_VERIFICATION or MORE_INFO_REQUIRED)
- `@Transactional` on write methods

---

#### Task B4 – OrganisationAdminService

**File to create:** `modules/organisation/application/service/OrganisationAdminService.java`

Methods:
- `listOrganisations(OrganisationStatus filterStatus)` — pageable list
- `getOrganisation(UUID id)` — full detail including verification
- `approveOrganisation(UUID id, User admin)` — status → APPROVED, audit log
- `rejectOrganisation(UUID id, User admin, String reason)` — status → REJECTED, audit log
- `requestMoreInfo(UUID id, User admin, String note)` — status → MORE_INFO_REQUIRED, audit log
- `suspendOrganisation(UUID id, User admin, String reason)` — status → SUSPENDED, audit log
- `reactivateOrganisation(UUID id, User admin)` — status → APPROVED, audit log

Each method:
- Checks the caller is an admin (via `AuthenticatedUserContext`)
- Validates the status transition is legal
- Writes to `organisation_audit_log`
- Is `@Transactional`

---

#### Task B5 – OrganisationController

**File to create:** `modules/organisation/infrastructure/web/OrganisationController.java`

Implements all user-facing endpoints from design section 2.3. Uses `@Valid` on request bodies.

---

#### Task B6 – OrganisationAdminController

**File to create:** `modules/organisation/infrastructure/web/OrganisationAdminController.java`

Implements all admin endpoints. Checks `AuthenticatedUserContext.getUser().isAdmin()` before each operation (returns 403 if not admin).

---

#### Task B7 – Exception handler additions

**File to modify:** `infrastructure/web/GlobalExceptionHandler.java`

Add:
- `OrganisationNotFoundException` → 404
- `OrganisationAlreadyExistsException` → 409
- `IllegalStateException` (for invalid status transitions) → 409
- `AccessDeniedException` → 403 (Spring Security)

---

#### Task B8 – Backend tests

**Files to create:**
- `OrganisationServiceTest.java` — unit tests for registration, duplicate prevention, status transitions
- `OrganisationAdminServiceTest.java` — unit tests for each admin decision + audit log
- `OrganisationControllerTest.java` — `@WebMvcTest` for 401, 403, and happy-path responses

---

### Phase C – Frontend

#### Task C1 – Auth service and callback handler

**Files to create:**
- `services/auth/authService.ts` — initiates Cognito Hosted UI redirect, handles callback token exchange, stores/clears access token
- `features/authentication/AuthCallbackPage.tsx` — handles `/auth/callback` route, exchanges code for token, redirects to dashboard

**Updated files:**
- `services/api/client.ts` — read token from `authService` and add `Authorization: Bearer` header
- `app/router.tsx` — add `/login`, `/auth/callback` routes

---

#### Task C2 – Protected route and login page

**Files to create:**
- `components/common/ProtectedRoute.tsx` — redirects to `/login` if no token
- `features/authentication/LoginPage.tsx` — "Sign in with Last Plate" button that initiates Cognito redirect

---

#### Task C3 – Register Organisation page

**File to create:** `features/organisations/RegisterOrganisationPage.tsx`

Form fields: organisation name, description, platform role (radio: Service Provider / Service Consumer), contact email, phone, address, city, country.

Calls `POST /api/v1/organisations`. On success, redirects to organisation dashboard.

---

#### Task C4 – Organisation Dashboard page

**File to create:** `features/organisations/OrganisationDashboardPage.tsx`

Shows:
- Organisation name and platform role
- Current status with a human-readable explanation
- Call-to-action based on status (e.g. "Submit verification" if PENDING_VERIFICATION)

---

#### Task C5 – Submit Verification page

**File to create:** `features/organisations/SubmitVerificationPage.tsx`

Form fields: organisation category, registration number (optional), primary contact name, activities description.

Calls `POST /api/v1/organisations/me/verification`. On success, redirects back to dashboard.

---

#### Task C6 – Admin pages

**Files to create:**
- `features/organisations/admin/AdminOrganisationListPage.tsx` — table of organisations with status filter, links to detail
- `features/organisations/admin/AdminOrganisationDetailPage.tsx` — full profile + verification + action buttons (Approve / Reject / More Info / Suspend / Reactivate)

**Service additions:**
- `services/api/organisationService.ts` — all API calls for organisation and admin endpoints

---

#### Task C7 – Navigation update

**File to modify:** `components/layout/Navigation.tsx`

Add links based on authentication state:
- Unauthenticated: Login
- Authenticated, no org: Register Organisation
- Authenticated, has org: Organisation Dashboard
- Admin: Admin panel link

---

#### Task C8 – Frontend tests

**Files to create:**
- `RegisterOrganisationPage.test.tsx` — form validation, role selection, submit
- `OrganisationDashboardPage.test.tsx` — status message rendering per status value

---

### Phase D – Integration Verification

#### Task D1 – End-to-end verification (manual)

Steps:
1. Set `COGNITO_ISSUER_URI` and start backend
2. Open frontend, click Login → Cognito Hosted UI opens
3. Register a user, verify email
4. Return to app, register an organisation as Service Provider
5. Submit verification information
6. Using an admin account (set `is_admin = true` in DB), approve the organisation
7. Confirm the dashboard shows APPROVED status
8. Confirm that accessing a protected future endpoint (food listing) would return 403 for a non-approved organisation

**Report:** startup status, JWT validation working (401 on unauthenticated), status transitions verified in DB.

---

## Task Dependency Map

```
A1 → A2 → A3 → A4
              ↓
     B1 → B2 → B3 → B4 → B5 → B6 → B7 → B8
                                          ↓
     C1 → C2 → C3 → C4 → C5 → C6 → C7 → C8
                                          ↓
                                         D1
```

---

*Tasks prepared for Product Owner review. Waiting for approval before implementation begins.*
