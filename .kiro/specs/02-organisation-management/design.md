# Specification 02 – Organisation Management
## design.md

**Status:** Approved  
**Priority:** P0  
**Dependencies:** requirements.md approved

---

## 1. Database Schema

### 1.1 New tables

**`users`**
```sql
CREATE TABLE users (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    cognito_subject     VARCHAR(255) NOT NULL UNIQUE,  -- Cognito sub claim
    email               VARCHAR(255) NOT NULL UNIQUE,
    display_name        VARCHAR(255),
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**`organisations`**
```sql
CREATE TYPE organisation_platform_role AS ENUM ('SERVICE_PROVIDER', 'SERVICE_CONSUMER');
CREATE TYPE organisation_status AS ENUM (
    'PENDING_VERIFICATION',
    'PENDING_REVIEW',
    'APPROVED',
    'MORE_INFO_REQUIRED',
    'REJECTED',
    'SUSPENDED'
);

CREATE TABLE organisations (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name                VARCHAR(255) NOT NULL,
    description         TEXT,
    platform_role       organisation_platform_role NOT NULL,
    status              organisation_status NOT NULL DEFAULT 'PENDING_VERIFICATION',
    contact_email       VARCHAR(255) NOT NULL,
    contact_phone       VARCHAR(50),
    address_line1       VARCHAR(255),
    address_line2       VARCHAR(255),
    city                VARCHAR(100),
    country             VARCHAR(100),
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**`organisation_members`**
```sql
CREATE TABLE organisation_members (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id             UUID NOT NULL REFERENCES users(id),
    organisation_id     UUID NOT NULL REFERENCES organisations(id),
    role                VARCHAR(50) NOT NULL DEFAULT 'OWNER',
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (user_id)  -- one organisation per user (MVP constraint)
);
```

**`organisation_verification`**
```sql
CREATE TABLE organisation_verification (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id         UUID NOT NULL REFERENCES organisations(id) UNIQUE,
    organisation_category   VARCHAR(100),
    registration_number     VARCHAR(100),
    primary_contact_name    VARCHAR(255) NOT NULL,
    activities_description  TEXT NOT NULL,
    submitted_at            TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

**`organisation_audit_log`**
```sql
CREATE TABLE organisation_audit_log (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    organisation_id     UUID NOT NULL REFERENCES organisations(id),
    actor_user_id       UUID REFERENCES users(id),
    action              VARCHAR(100) NOT NULL,  -- APPROVED, REJECTED, SUSPENDED, etc.
    reason              TEXT,
    created_at          TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

### 1.2 Migration file
`V002__organisation_schema.sql`

---

## 2. Backend Design

### 2.1 Package structure additions

```
modules/
└── organisation/
    ├── domain/
    │   ├── model/
    │   │   ├── Organisation.java          (JPA entity)
    │   │   ├── OrganisationMember.java    (JPA entity)
    │   │   ├── OrganisationVerification.java (JPA entity)
    │   │   ├── OrganisationAuditLog.java  (JPA entity)
    │   │   ├── PlatformRole.java          (enum)
    │   │   └── OrganisationStatus.java    (enum)
    │   └── exception/
    │       ├── OrganisationNotFoundException.java
    │       └── OrganisationAlreadyExistsException.java
    ├── application/
    │   └── service/
    │       ├── OrganisationService.java
    │       └── OrganisationAdminService.java
    └── infrastructure/
        ├── persistence/
        │   ├── OrganisationRepository.java
        │   ├── OrganisationMemberRepository.java
        │   ├── OrganisationVerificationRepository.java
        │   └── OrganisationAuditLogRepository.java
        └── web/
            ├── OrganisationController.java
            ├── OrganisationAdminController.java
            └── dto/
                ├── RegisterOrganisationRequest.java
                ├── SubmitVerificationRequest.java
                ├── OrganisationResponse.java
                ├── OrganisationSummaryResponse.java
                ├── AdminDecisionRequest.java
                └── AuditLogResponse.java

modules/
└── identity/
    ├── domain/model/
    │   └── User.java                      (JPA entity)
    └── infrastructure/
        ├── persistence/
        │   └── UserRepository.java
        └── web/
            └── dto/
                └── UserProfileResponse.java

infrastructure/
└── security/
    ├── JwtAuthenticationFilter.java
    ├── CognitoJwtValidator.java
    ├── SecurityConfiguration.java
    └── AuthenticatedUser.java             (request-scoped security context)
```

### 2.2 Security infrastructure

**JwtAuthenticationFilter** – extends `OncePerRequestFilter`:
- Extracts `Authorization: Bearer <token>` header
- Calls `CognitoJwtValidator.validate(token)`
- On success: sets `UsernamePasswordAuthenticationToken` in `SecurityContextHolder`
- On failure: returns 401

**CognitoJwtValidator**:
- Fetches Cognito JWKS from `https://cognito-idp.{region}.amazonaws.com/{userPoolId}/.well-known/jwks.json`
- Validates JWT signature, expiry, issuer, audience
- Returns the `sub` claim (Cognito subject) on success
- Uses `spring-boot-starter-oauth2-resource-server` for JWKS validation

**SecurityConfiguration** – lambda DSL only:
```java
http
  .csrf(csrf -> csrf.disable())
  .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
  .authorizeHttpRequests(auth -> auth
      .requestMatchers("/api/v1/health").permitAll()
      .anyRequest().authenticated()
  )
  .oauth2ResourceServer(oauth2 -> oauth2
      .jwt(jwt -> jwt.decoder(cognitoJwtDecoder()))
  );
```

> **New dependency required:** `spring-boot-starter-oauth2-resource-server`
> This is part of the Spring Security / Spring Boot approved stack (Spring Security 7 ships this module). It provides JWKS-based JWT validation without introducing any unapproved technology.

**User resolution**:
- After JWT validation, a `UserResolutionFilter` looks up or creates the application `User` record using the Cognito `sub` claim
- The `User` is stored in a request-scoped `AuthenticatedUser` bean
- Controllers obtain the current user via `@AuthenticatedUser` annotation or direct injection

### 2.3 Key API endpoints

| Method | Path | Auth | Description |
|---|---|---|---|
| GET | `/api/v1/health` | Public | (existing) |
| POST | `/api/v1/organisations` | JWT | Register new organisation |
| GET | `/api/v1/organisations/me` | JWT | Get current user's organisation |
| PUT | `/api/v1/organisations/me` | JWT | Update organisation profile |
| POST | `/api/v1/organisations/me/verification` | JWT | Submit verification info |
| GET | `/api/v1/admin/organisations` | JWT + Admin | List all organisations (filterable by status) |
| GET | `/api/v1/admin/organisations/{id}` | JWT + Admin | Get organisation detail |
| POST | `/api/v1/admin/organisations/{id}/approve` | JWT + Admin | Approve organisation |
| POST | `/api/v1/admin/organisations/{id}/reject` | JWT + Admin | Reject with reason |
| POST | `/api/v1/admin/organisations/{id}/request-info` | JWT + Admin | Request more info |
| POST | `/api/v1/admin/organisations/{id}/suspend` | JWT + Admin | Suspend with reason |
| POST | `/api/v1/admin/organisations/{id}/reactivate` | JWT + Admin | Reactivate suspended org |
| GET | `/api/v1/admin/organisations/{id}/audit-log` | JWT + Admin | View audit log |

**Administrator identity**: For the MVP, an administrator is a user whose Cognito account has the `custom:role` claim set to `ADMIN`, or whose `users` record has `is_admin = true`. The backend checks this flag; it is set manually in the database for the initial administrator account.

### 2.4 Exception handling additions to GlobalExceptionHandler

Add handlers for:
- `OrganisationNotFoundException` → 404
- `OrganisationAlreadyExistsException` → 409
- `AccessDeniedException` (Spring Security) → 403

### 2.5 Cognito environment variables

```yaml
# application.yml additions
spring:
  security:
    oauth2:
      resourceserver:
        jwt:
          issuer-uri: ${COGNITO_ISSUER_URI}
          # issuer-uri format: https://cognito-idp.{region}.amazonaws.com/{userPoolId}
```

Required env vars:
- `COGNITO_ISSUER_URI` — full Cognito issuer URI
- `COGNITO_USER_POOL_ID` — for admin identity checks (optional fallback)

---

## 3. Frontend Design

### 3.1 New feature directories

```
features/
├── authentication/
│   ├── LoginPage.tsx
│   ├── RegisterPage.tsx
│   └── authService.ts           (Cognito Hosted UI or Amplify-free direct flow)
└── organisations/
    ├── RegisterOrganisationPage.tsx
    ├── OrganisationDashboardPage.tsx
    ├── SubmitVerificationPage.tsx
    └── admin/
        ├── AdminOrganisationListPage.tsx
        └── AdminOrganisationDetailPage.tsx

services/api/
└── organisationService.ts

types/
└── organisation.ts
```

### 3.2 Authentication approach

**No AWS Amplify.** Per the approved tech stack, Amplify is not approved. Authentication will use:
- Cognito **Hosted UI** redirect flow (OAuth 2.0 Authorization Code + PKCE)
- Tokens stored in `localStorage` (access token only; refresh token in memory)
- `authService.ts` handles the redirect, token exchange, and logout

This approach requires zero unapproved dependencies beyond what ships with the browser.

**New frontend routes:**
```
/login                   → LoginPage (redirects to Cognito Hosted UI)
/auth/callback           → handles OAuth callback, stores token, redirects to /
/register                → RegisterPage (redirects to Cognito Hosted UI registration)
/organisations/new       → RegisterOrganisationPage (protected)
/organisations/dashboard → OrganisationDashboardPage (protected)
/organisations/verify    → SubmitVerificationPage (protected)
/admin/organisations     → AdminOrganisationListPage (admin only)
/admin/organisations/:id → AdminOrganisationDetailPage (admin only)
```

### 3.3 Protected route wrapper

A `ProtectedRoute` component checks for a valid token before rendering the route. If no token, redirects to `/login`.

### 3.4 API service additions

`organisationService.ts` calls all organisation endpoints using the existing `apiRequest` client, adding an `Authorization: Bearer <token>` header via an updated `client.ts`.

---

## 4. Testing Strategy

### Backend tests

- `OrganisationServiceTest` — unit tests for status transitions, validation, duplicate detection
- `OrganisationControllerTest` — `@WebMvcTest` for each endpoint: 401 without JWT, 403 wrong role, 200/201/404 happy paths
- `OrganisationAdminServiceTest` — unit tests for each admin decision with audit log verification

### Frontend tests

- `RegisterOrganisationPage.test.tsx` — form validation, submit behaviour
- `OrganisationDashboardPage.test.tsx` — renders correct status message per organisation status

---

## 5. Dependency Note

`spring-boot-starter-oauth2-resource-server` is required. This is part of the Spring Security umbrella (Spring Security 7 ships this module with Spring Boot 4.2.0). It is consistent with the approved stack and does not introduce any prohibited technology. **Product Owner approval is required before adding it to `pom.xml`.**

---

*Prepared for Product Owner review.*
