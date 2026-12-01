# Specification 00 – Project Foundation
## requirements.md

**Status:** Approved
**Priority:** P0
**Depends on:** None

---

## 1. Purpose

This specification establishes the complete project skeleton for Last Plate: the repository structure, frontend application foundation, backend application foundation, database connectivity, migration tooling, API conventions, and development configuration.

No business functionality is implemented here. The outcome is a working, runnable pair of applications that can communicate with each other and with the development database, ready to receive feature implementation from Specification 01 onwards.

---

## 2. Compatibility Notice – Spring Boot 4.2.0

The Product Owner has approved Spring Boot 4.2.0, subject to dependency compatibility verification. The following findings are reported before design begins.

### 2.1 Confirmed compatibility

| Component | Version bundled with Boot 4.2.0 | Java 21 compatible |
|---|---|---|
| Spring Framework | 7.1.0 | Yes |
| Spring Security | 7.2.0 | Yes |
| Spring Data JPA | 4.2.x | Yes |
| Hibernate ORM | 7.4.x | Yes |
| Tomcat Embedded | 11.0.x | Yes |
| JUnit 5 | Included via `spring-boot-starter-test` | Yes |
| Mockito | Included via `spring-boot-starter-test` | Yes |

Spring Boot 4.2.0 requires Java 17 as a minimum and is compatible with Java 21 and beyond. Java 21 is confirmed compatible.

### 2.2 Breaking changes in Spring Boot 4.x that affect this project

The following Boot 4 breaking changes must be accounted for during design and implementation.

**Testing – `@MockBean` removed:**
`@MockBean` and `@SpyBean` were removed in Spring Boot 4.0. The replacement is `@MockitoBean` (and `@MockitoSpyBean`). All test code in this project must use `@MockitoBean`.

**Testing – `TestRestTemplate` deprecated:**
`TestRestTemplate` is deprecated in Boot 4.2.0 in favour of `RestTestClient`. New tests must use `RestTestClient` via `@AutoConfigureRestTestClient`.

**HTTP client – `RestTemplate` deprecated:**
`RestTemplate` is deprecated as of Spring Boot 4.2.0 / Spring Framework 7. The replacement for outbound HTTP calls is `RestClient` (synchronous) or `WebClient` (reactive). This project uses `RestClient` where backend-to-backend HTTP calls are required.

**Flyway – starter dependency changed:**
In Spring Boot 4.x, `flyway-core` alone does not trigger auto-configuration. The `spring-boot-starter-flyway` starter is required, and the `flyway-database-postgresql` module must be added separately to enable PostgreSQL dialect support. Both must be included in `pom.xml`.

**Jackson 3:**
Spring Boot 4.x ships Jackson 3 as the default JSON library. Package names have changed from `com.fasterxml.jackson` conventions in some areas. No Jackson 3 issues are expected for this project's standard use, but code must not import removed or relocated Jackson 2 types.

**Security DSL:**
The method-chaining `HttpSecurity` DSL is removed in Spring Security 7. All security configuration must use the lambda DSL (`http.authorizeHttpRequests(auth -> auth...)`). No method-chaining style is permitted.

### 2.3 Flyway and PostgreSQL version compatibility

One open compatibility risk has been identified: a known issue in which Flyway does not recognise newer PostgreSQL versions (e.g. PostgreSQL 17 or 18) and throws "Unsupported Database" at startup. This is resolved by ensuring the managed Flyway version via `spring-boot-starter-flyway` is current enough to recognise the installed PostgreSQL version. If a local PostgreSQL installation is on version 17 or 18, explicit Flyway version overrides may be needed in `pom.xml`.

**This risk must be tested during Spec 00 implementation and reported before Spec 01 begins.**

### 2.4 Summary verdict

Spring Boot 4.2.0 with Java 21 is confirmed compatible with all approved dependencies, subject to:
- Using `spring-boot-starter-flyway` and `flyway-database-postgresql` (not `flyway-core` alone)
- Using `@MockitoBean` instead of `@MockBean` throughout
- Using lambda DSL for Spring Security configuration
- Verifying Flyway-PostgreSQL version compatibility during implementation

No blocking compatibility issue exists. The Product Owner's choice of Spring Boot 4.2.0 may proceed.

---

## 3. Functional Requirements

### FR-00-01: Repository structure

The repository must follow the structure defined in `structure.md`:

- `.kiro/` committed and containing the approved steering files and spec directories
- `frontend/` directory containing the initialised React application
- `backend/` directory containing the initialised Spring Boot application
- `docs/` directory preserving the four approved project documents with original filenames
- `scripts/` directory present (empty until needed)
- `.gitignore` expanded to cover Java, Node.js, IDE and environment files
- `README.md` expanded with project description and local setup instructions
- `CONTRIBUTING.md` created with development guidelines

### FR-00-02: Backend application initialisation

The backend must:

- Use Java 21 and Spring Boot 4.2.0
- Use Maven as the build tool
- Use the confirmed Java package namespace `za.co.y2ih.lastplate`
- Establish the approved module structure under `modules/` and `infrastructure/`
- Configure YAML application profiles for local, test and production environments
- Connect to a local PostgreSQL development database
- Apply Flyway migrations automatically on startup
- Expose a public health endpoint at `GET /api/v1/health`
- Return a standardised JSON response from the health endpoint
- Establish a global exception handler returning standardised error responses
- Start successfully with no errors

### FR-00-03: Frontend application initialisation

The frontend must:

- Use React, TypeScript and Vite
- Use npm as the package manager
- Configure Tailwind CSS
- Configure shadcn/ui
- Configure React Router with an initial route
- Establish the approved feature-based directory structure
- Provide a shared API service layer configured to point to the backend base URL
- Render a placeholder application shell with navigation structure appropriate for the three user roles (Service Provider, Service Consumer, Administrator)
- Start successfully with no errors

### FR-00-04: Frontend–backend communication

The frontend and backend must be able to communicate:

- The frontend must successfully call `GET /api/v1/health` and display the response
- CORS must be configured on the backend to accept requests from the local frontend origin
- The API base URL must be configurable through an environment variable, not hardcoded

### FR-00-05: Database connectivity and migrations

The backend must:

- Connect to a local PostgreSQL database using externally configured credentials
- Run Flyway migrations automatically on startup
- Include an initial migration that creates a `schema_version` or equivalent record confirming Flyway is active
- Use `spring.jpa.hibernate.ddl-auto=validate` (Hibernate must not create or alter tables)

### FR-00-06: Standardised API conventions

The backend must establish conventions that all subsequent specifications will follow:

- Base path: `/api/v1`
- JSON request and response bodies
- A standard success response wrapper (or confirm that raw entity responses are used consistently)
- A standard error response body with: `errorCode`, `message`, `timestamp`, and optional `details`
- HTTP status codes applied consistently per `security.md`
- Global exception handler mapping domain exceptions to appropriate HTTP responses

### FR-00-07: Development configuration

The project must include:

- `application-local.yml` for local development with environment-variable placeholders for all sensitive values
- `application-test.yml` for test configuration
- `.env.example` in the frontend with all required frontend environment variables documented
- A `README.md` with instructions sufficient for a developer to run both applications locally from a clean checkout

---

## 4. Non-Functional Requirements

### NFR-00-01: No business logic

Specification 00 must not implement any authentication, organisation, donation or business logic. Those belong to Specifications 01 and beyond.

### NFR-00-02: Structural compliance

The generated project structure must match the approved structure defined in `structure.md`. Kiro must not create directories or files beyond what this specification requires.

### NFR-00-03: No hardcoded secrets

All database credentials, API URLs and configuration values must be supplied through environment variables. No secrets may be hardcoded in any committed file.

### NFR-00-04: Tests present and passing

At minimum, the following must pass:

- Backend: a test confirming the application context loads successfully
- Backend: a test confirming the health endpoint returns HTTP 200
- Frontend: basic rendering tests confirming the application shell loads

### NFR-00-05: Dependency hygiene

No dependency may be added beyond those required by this specification. Each backend dependency must be justified against the approved stack. Frontend dependencies beyond the approved core stack require the Product Owner approval process described in `tech.md`.

---

## 5. Frontend Library Evaluation

The Product Owner has instructed that the following libraries be evaluated in the design phase before approval is requested. This requirement captures what must be evaluated.

### 5.1 HTTP client: native fetch vs Axios

Evaluate native browser `fetch` for all API communication from the React frontend. Assess:
- Suitability for TanStack Query integration (which manages request lifecycle)
- Request/response interceptor needs (authentication token injection)
- Error handling behaviour
- Bundle size impact of Axios vs no additional dependency

### 5.2 Form handling: React Hook Form

Evaluate React Hook Form for form state management. Assess:
- Suitability for the forms required in the MVP (listing creation, organisation registration, donation requests)
- Integration with shadcn/ui form components
- Bundle size

### 5.3 Schema validation: Zod

Evaluate Zod for frontend schema validation. Assess:
- Use alongside or independently of React Hook Form
- Usefulness for type-safe API response parsing
- Bundle size

The design must present a recommendation with reasoning for each. None of these libraries are approved until the Product Owner reviews the design.

---

## 6. Out of Scope for This Specification

The following are explicitly excluded and must not be implemented:

- AWS Cognito configuration or integration
- User authentication or registration
- Organisation models or database tables
- Any donation-related models or endpoints
- Frontend login screens or protected routes
- AWS infrastructure provisioning (S3, SES, RDS)
- Production deployment configuration

---

## 7. Acceptance Criteria

Specification 00 is complete when:

- [ ] The backend starts successfully on `localhost:8080` (or approved port)
- [ ] The backend connects to the local PostgreSQL database
- [ ] Flyway migrations run successfully on startup
- [ ] `GET /api/v1/health` returns HTTP 200 with a JSON body
- [ ] The global exception handler returns a standardised error body for unhandled exceptions
- [ ] The frontend starts successfully on `localhost:5173` (or approved port)
- [ ] The frontend renders the application shell without errors
- [ ] The frontend successfully calls the backend health endpoint
- [ ] CORS is configured to allow frontend-to-backend communication locally
- [ ] All backend startup tests pass
- [ ] All frontend rendering tests pass
- [ ] No secrets are present in any committed file
- [ ] The `.gitignore` covers all required file types
- [ ] The `README.md` contains accurate local setup instructions
- [ ] The project structure matches `structure.md`

---

## 8. Dependencies and Prerequisites

| Item | Status |
|---|---|
| Java 21 installed locally | Required before implementation |
| Maven 3.6.3+ installed locally | Required before implementation |
| PostgreSQL installed locally with PostGIS | Required before implementation |
| Node.js (LTS) and npm installed locally | Required before implementation |
| Local database created for development | Required before implementation |

**The Product Owner must confirm that the local development environment meets these prerequisites before Spec 00 implementation begins.**

---

*Document prepared by Kiro for Product Owner review.*
*No implementation has begun. Waiting for approval before proceeding to Phase 2 (design.md).*
