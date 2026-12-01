# Specification 00 – Project Foundation
## tasks.md

**Status:** Approved
**Priority:** P0
**Depends on:** requirements.md (Approved), design.md (Approved)

---

## Approved Decisions

| Decision | Approved value |
|---|---|
| Java package namespace | `za.co.y2ih.lastplate` |
| Spring Boot version | 4.2.0 |
| Java version | 21 |
| Database migration tool | Flyway |
| Frontend package manager | npm |
| HTTP client | Native `fetch` with thin wrapper |
| React Hook Form | Deferred to Spec 02 |
| Zod | Deferred to Spec 02 |

---

## Environment Note – Maven JAVA_HOME

**Finding during Task A1:** The Maven installation on this machine has `JAVA_HOME` configured to JDK 8 by default. Spring Boot 4.2.0 requires Java 17+ at compile time (class file version 61). Maven must be invoked with `JAVA_HOME` set to `C:\Program Files\Java\jdk-21`.

All Maven commands in this specification must be run as:
```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"; mvn <goal>
```

This will be documented in `README.md`. The Product Owner should consider setting `JAVA_HOME` permanently in their system environment variables to avoid this on every session.

---

## Prerequisites

The following must be in place on the local development machine before any task is started. Kiro must not begin implementation until the Product Owner confirms these are ready.

- [ ] Java 21 installed (`java -version` reports 21.x)
- [ ] Maven 3.6.3+ installed (`mvn -version` reports 3.6.3 or higher)
- [ ] Node.js LTS and npm installed (`node -version`, `npm -version`)
- [ ] PostgreSQL installed locally with PostGIS extension available
- [ ] A local development database created (e.g. `lastplate_dev`)
- [ ] A local test database created (e.g. `lastplate_test`)
- [ ] PostGIS extension enabled on both databases (`CREATE EXTENSION IF NOT EXISTS postgis;`)
- [ ] A local database user created with access to both databases

---

## Task List

Tasks are grouped into four phases. Each phase must be completed before the next begins. Within a phase, tasks may be executed sequentially.

---

### Phase A – Backend Project Initialisation

#### Task A1 – Create the Maven project skeleton

**Files to create:**
- `backend/pom.xml`
- `backend/.mvn/wrapper/maven-wrapper.properties`
- `backend/src/main/java/za/co/y2ih/lastplate/LastPlateApplication.java`
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/application-local.yml`
- `backend/src/main/resources/application-test.yml`
- `backend/src/test/java/za/co/y2ih/lastplate/LastPlateApplicationTest.java`

**pom.xml must include:**
- Parent: `spring-boot-starter-parent` version `4.2.0`
- Java version property: `21`
- Dependencies exactly as specified in `design.md` section 2.2 (web, data-jpa, validation, postgresql, hibernate-spatial, spring-boot-starter-flyway, flyway-database-postgresql, spring-boot-starter-test)
- Spring Security must **not** be included
- Maven compiler plugin configured for Java 21
- Maven wrapper (`mvnw`, `mvnw.cmd`) generated

**Application entry point:**
```java
package za.co.y2ih.lastplate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LastPlateApplication {

    public static void main(String[] args) {
        SpringApplication.run(LastPlateApplication.class, args);
    }
}
```

**Acceptance criteria:**
- `mvn compile` completes with no errors
- `mvn dependency:tree` lists all required dependencies and no Spring Security

---

#### Task A2 – Establish the backend module and infrastructure directory structure

**Directories to create** (empty packages with `.gitkeep` or placeholder files):

```
backend/src/main/java/za/co/y2ih/lastplate/
├── modules/
│   ├── identity/
│   ├── organisation/
│   ├── foodlisting/
│   ├── discovery/
│   ├── donation/
│   ├── delivery/
│   ├── handover/
│   ├── trustandsafety/
│   └── reporting/
└── infrastructure/
    ├── security/
    ├── persistence/
    ├── storage/
    ├── email/
    ├── configuration/
    └── web/
        └── dto/
```

**Acceptance criteria:**
- Directory structure matches `structure.md`
- No implementation code in module directories (empty packages only)

---

#### Task A3 – Create YAML application configuration files

**Files to create/update:**
- `backend/src/main/resources/application.yml`
- `backend/src/main/resources/application-local.yml`
- `backend/src/main/resources/application-test.yml`

Configuration content as specified in `design.md` section 2.3.

**Key requirements:**
- `spring.jpa.hibernate.ddl-auto=validate` in base `application.yml`
- Database credentials use environment variable references with safe local defaults in `application-local.yml`
- `ddl-auto=validate` must be maintained; Hibernate must not create or modify tables
- The `api.base-path` property set to `/api/v1`

**Acceptance criteria:**
- No credentials hardcoded in any committed file
- Local development database URL is configurable via `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` environment variables

---

#### Task A4 – Create Flyway initial migration

**File to create:**
- `backend/src/main/resources/db/migration/V001__initial_schema.sql`

Content as specified in `design.md` section 2.4.

**Key requirements:**
- Creates `platform_info` table
- Inserts one confirmation row
- Includes `SELECT PostGIS_Version()` to fail fast if PostGIS is not installed
- Uses `CREATE TABLE IF NOT EXISTS` for safety

**Acceptance criteria:**
- Flyway applies V001 successfully on first backend startup
- `SELECT PostGIS_Version()` succeeds, confirming PostGIS is active
- Flyway schema history table created by Flyway automatically

---

#### Task A5 – Implement the health endpoint

**Files to create:**
- `backend/src/main/java/za/co/y2ih/lastplate/infrastructure/web/dto/HealthResponse.java`
- `backend/src/main/java/za/co/y2ih/lastplate/modules/health/HealthController.java`

Implementation as specified in `design.md` section 2.5.

**Key requirements:**
- Uses `@RestController` and `@RequestMapping("${api.base-path}/health")`
- Returns `HealthResponse` record with `status`, `application`, `version`, `timestamp`
- Must not require authentication (public endpoint)
- Port must be configurable via `server.port` property (default 8080)

**Acceptance criteria:**
- `GET /api/v1/health` returns HTTP 200 with correct JSON body
- Endpoint is accessible without an authentication token

---

#### Task A6 – Implement the global exception handler and error DTOs

**Files to create:**
- `backend/src/main/java/za/co/y2ih/lastplate/infrastructure/web/dto/ErrorResponse.java`
- `backend/src/main/java/za/co/y2ih/lastplate/infrastructure/web/GlobalExceptionHandler.java`

Implementation as specified in `design.md` section 2.6.

**Key requirements:**
- Uses `@RestControllerAdvice`
- Handles `Exception.class` as the base catch-all
- Returns `ErrorResponse` record with `errorCode`, `message`, `timestamp`, `path`
- Returns HTTP 500 for unhandled exceptions
- Must not expose stack traces or internal details in the response body
- Logs the full technical detail server-side at ERROR level

**Acceptance criteria:**
- An unhandled exception returns HTTP 500 with the standard `ErrorResponse` body
- No stack trace appears in the HTTP response

---

#### Task A7 – Configure CORS

**File to create:**
- `backend/src/main/java/za/co/y2ih/lastplate/infrastructure/configuration/WebCorsConfiguration.java`

Implementation as specified in `design.md` section 2.7.

**Key requirements:**
- Allowed origins read from `cors.allowed-origins` property
- Default value: `http://localhost:5173`
- Methods: GET, POST, PUT, DELETE, OPTIONS
- Credentials allowed
- Applied to all paths (`/**`)

**Acceptance criteria:**
- Frontend at `localhost:5173` can call backend at `localhost:8080` without CORS errors
- Wildcard origins are not permitted

---

#### Task A8 – Write backend tests

**Files to create:**
- `backend/src/test/java/za/co/y2ih/lastplate/LastPlateApplicationTest.java`
- `backend/src/test/java/za/co/y2ih/lastplate/modules/health/HealthControllerTest.java`

Implementation as specified in `design.md` section 2.8.

**Key requirements:**
- `LastPlateApplicationTest` uses `@SpringBootTest` and `@ActiveProfiles("test")`
- `HealthControllerTest` uses `@WebMvcTest(HealthController.class)`
- Uses `MockMvc` to test the health endpoint response
- Uses `@MockitoBean` annotation (not `@MockBean`)
- Both tests must pass with `mvn test`

**Acceptance criteria:**
- `mvn test` passes with both tests green
- No use of removed `@MockBean` annotation
- Tests run against `application-test.yml` configuration

---

#### Task A9 – Verify backend startup and Flyway migration

**Manual verification task (not automated).**

Steps:
1. Set environment variables: `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
2. Set `SPRING_PROFILES_ACTIVE=local`
3. Run `mvn spring-boot:run`
4. Confirm no startup errors
5. Confirm Flyway migration V001 applied successfully (check logs)
6. Confirm `GET /api/v1/health` returns HTTP 200
7. Run `mvn test` and confirm all tests pass

**Report to Product Owner:**
- Backend startup status (success / failure with error detail)
- Flyway migration outcome
- Flyway/PostgreSQL version compatibility (no "Unsupported Database" error)
- Test results

**If the Flyway/PostgreSQL "Unsupported Database" error occurs:**
- Check the Flyway version bundled with Spring Boot 4.2.0 via `mvn dependency:tree`
- Override the Flyway version in `pom.xml` to a version that supports the installed PostgreSQL version
- Document the override and the reason in a comment in `pom.xml`
- Report the override to the Product Owner before proceeding

---

### Phase B – Frontend Project Initialisation

#### Task B1 – Scaffold the Vite + React + TypeScript project

**Commands to run (in order, in `frontend/` directory):**
```bash
npm create vite@latest . -- --template react-ts
npm install
```

**After scaffold:**
- Verify `package.json` matches the design (React, TypeScript, Vite)
- Remove default Vite placeholder files (`src/App.css`, `src/assets/react.svg`, default `src/App.tsx` content)
- Keep `index.html`, `src/main.tsx`, `src/vite-env.d.ts`

**Acceptance criteria:**
- `npm run dev` starts the development server without errors
- No unnecessary boilerplate files remain

---

#### Task B2 – Install approved npm dependencies

**Run:**
```bash
npm install react-router-dom @tanstack/react-query
npm install -D tailwindcss @tailwindcss/vite @types/node vitest @testing-library/react @testing-library/jest-dom
```

**Key requirements:**
- No other packages may be installed without Product Owner approval
- React Hook Form and Zod are deferred to Spec 02 and must not be installed now

**Acceptance criteria:**
- `package.json` contains only the approved dependencies
- `npm install` completes with no unresolved peer dependency errors

---

#### Task B3 – Configure Vite and TypeScript

**Files to update:**
- `frontend/vite.config.ts` – path alias (`@/`), Tailwind CSS v4 plugin, dev server proxy
- `frontend/tsconfig.json` – path mapping for `@/`
- `frontend/tsconfig.app.json` – strict TypeScript, path mapping

Configuration content as specified in `design.md` sections 3.3 and 3.4.

**Key requirements:**
- `@/` alias resolves to `src/`
- Vite dev proxy routes `/api/*` to `http://localhost:8080`
- TypeScript strict mode enabled

**Acceptance criteria:**
- `import { something } from "@/components/..."` resolves correctly
- `npm run build` completes without TypeScript errors

---

#### Task B4 – Configure Tailwind CSS

**File to update:**
- `frontend/src/styles/index.css` – replace content with `@import "tailwindcss";`

**File to update:**
- `frontend/src/main.tsx` – import `./styles/index.css`

Tailwind CSS v4 uses the Vite plugin approach; no `tailwind.config.js` is required unless shadcn/ui requires v3 compatibility.

**If shadcn/ui requires Tailwind v3 during `npx shadcn@latest init`:**
- Use Tailwind v3 configuration instead
- Document the version discrepancy and report to Product Owner
- Create `tailwind.config.js` as required by Tailwind v3 setup

**Acceptance criteria:**
- Tailwind utility classes apply correctly in the browser
- No CSS import errors

---

#### Task B5 – Initialise shadcn/ui

**Run:**
```bash
npx shadcn@latest init
```

**During initialisation:**
- Select Neutral as the base colour
- Accept defaults for other prompts
- This creates `components.json` and configures the `src/components/ui/` directory

**Add an initial component to confirm setup:**
```bash
npx shadcn@latest add button
```

**Acceptance criteria:**
- `components.json` created
- `src/components/ui/button.tsx` created
- Button component can be imported and renders without error

---

#### Task B6 – Create the approved directory structure

**Directories to create:**
```
frontend/src/
├── app/
├── components/
│   ├── layout/
│   ├── common/
│   └── ui/           (created by shadcn in Task B5)
├── features/
│   ├── authentication/
│   ├── organisations/
│   ├── donations/
│   ├── discovery/
│   ├── requests/
│   ├── handovers/
│   ├── administration/
│   ├── reporting/
│   └── health/
├── services/
│   └── api/
├── hooks/
├── types/
├── lib/
└── styles/
```

Feature directories other than `health/` will be empty placeholders. Add a `.gitkeep` file to each empty directory.

**Acceptance criteria:**
- Directory structure matches `structure.md`
- No implementation in feature directories other than `health/`

---

#### Task B7 – Implement the API service layer

**Files to create:**
- `frontend/src/services/api/client.ts`
- `frontend/src/services/api/healthService.ts`
- `frontend/src/types/api.ts`

Implementation as specified in `design.md` sections 3.6 and 3.4.

**Key requirements:**
- `client.ts` wraps native `fetch` with error handling and JSON content-type header
- API base URL from `VITE_API_BASE_URL` env variable (default: `""` to use Vite proxy)
- `healthService.ts` calls `GET /health` and returns `HealthResponse`
- `HealthResponse` type defined in `types/api.ts`

**Acceptance criteria:**
- `healthService.check()` returns a `HealthResponse` when backend is running
- 4xx and 5xx responses are thrown as errors, not silently swallowed

---

#### Task B8 – Implement the application shell and routing

**Files to create:**
- `frontend/src/main.tsx` (update)
- `frontend/src/app/App.tsx`
- `frontend/src/app/router.tsx`
- `frontend/src/app/providers.tsx`
- `frontend/src/components/layout/AppLayout.tsx`
- `frontend/src/components/layout/Navigation.tsx`
- `frontend/src/features/health/HealthCheck.tsx`

Implementation as specified in `design.md` sections 3.7 and the application structure.

**Key requirements:**
- `App.tsx` wraps the application in `QueryClientProvider`
- `router.tsx` defines the initial route structure
- `AppLayout.tsx` renders a navigation bar and `<Outlet />`
- `Navigation.tsx` shows the application name
- `HealthCheck.tsx` calls the health API and displays the result
- Loading, error, and success states all handled

**Acceptance criteria:**
- Application renders in browser without console errors
- `HealthCheck` component displays backend status when backend is running
- `HealthCheck` component displays an error message when backend is unreachable

---

#### Task B9 – Create environment configuration files

**Files to create:**
- `frontend/.env.example`

Content as specified in `design.md` section 3.8.

**Verify `.gitignore` includes:**
```
frontend/.env
frontend/.env.local
frontend/.env.production
```

**Acceptance criteria:**
- `.env.example` committed with placeholder values only
- Actual `.env` files are gitignored

---

#### Task B10 – Write frontend tests

**Files to create:**
- Test configuration in `vite.config.ts` (Vitest setup)
- `frontend/src/features/health/HealthCheck.test.tsx`

Implementation as specified in `design.md` section 6.2.

**Key requirements:**
- Uses Vitest and React Testing Library
- Mocks `healthService.check` using `vi.mock`
- Tests that health data renders when API call resolves
- Tests that an error message renders when API call rejects

**Acceptance criteria:**
- `npm test` (or `npx vitest run`) passes with all frontend tests green

---

### Phase C – Integration and Repository

#### Task C1 – Verify full integration

**Manual verification task.**

Steps:
1. Start backend: `mvn spring-boot:run -Dspring-boot.run.profiles=local`
2. Start frontend: `npm run dev`
3. Open browser at `http://localhost:5173`
4. Confirm the Last Plate navigation header renders
5. Confirm the health check component displays backend status `UP`
6. Open browser dev tools – confirm no CORS errors
7. Stop the backend
8. Confirm the health check component displays an error state (not a crash)

**Acceptance criteria:**
- Full-stack communication confirmed
- Both success and error states behave correctly in the UI

---

#### Task C2 – Expand `.gitignore`

**File to update:** `.gitignore` (repository root)

**Replace the existing minimal content with comprehensive coverage:**

```gitignore
# Java / Maven
target/
*.class
*.jar
*.war
*.ear
.mvn/repository/
!.mvn/wrapper/maven-wrapper.jar

# Spring Boot
application-local.yml
application-production.yml

# IDE
.idea/
*.iml
.vscode/
*.code-workspace
.classpath
.project
.settings/

# Node.js / npm
node_modules/
frontend/dist/
frontend/build/
frontend/.cache/
npm-debug.log*
yarn-debug.log*
yarn-error.log*

# Environment files (secrets)
.env
.env.local
.env.production
.env.staging
*.pem
*.p12
*.jks
*.key

# OS
.DS_Store
Thumbs.db
desktop.ini

# Logs
*.log
logs/

# Test output
target/surefire-reports/
frontend/coverage/
```

**Note on `application-local.yml`:**
This file contains environment-variable references but may accidentally receive real credentials during development. Gitignoring it by name prevents accidental commits. Developers should run with `SPRING_PROFILES_ACTIVE=local` and supply credentials via environment variables.

**Alternative:** If the team prefers to commit `application-local.yml` (as it contains only placeholders), remove it from `.gitignore` and add a note in `README.md` to never store real credentials there.

**Decision required:** Confirm whether `application-local.yml` should be gitignored. Default recommendation: **gitignore it** to be safe.

**Acceptance criteria:**
- `git status` shows no tracked secrets or credentials
- Build artifacts and `node_modules/` not tracked

---

#### Task C3 – Expand README.md

**File to update:** `README.md` (repository root)

**Replace the existing placeholder with:**

```markdown
# Last Plate

Last Plate is a food rescue platform connecting organisations with surplus edible food to soup kitchens and community feeding organisations.

Built for the Kiroween 2026 Hackathon – Y2iH (Year To Improve Humanity) initiative.

## Prerequisites

- Java 21
- Maven 3.6.3+
- Node.js (LTS) and npm
- PostgreSQL with PostGIS extension

## Local Database Setup

```sql
-- Run as a PostgreSQL superuser
CREATE DATABASE lastplate_dev;
CREATE DATABASE lastplate_test;
CREATE USER lastplate WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE lastplate_dev TO lastplate;
GRANT ALL PRIVILEGES ON DATABASE lastplate_test TO lastplate;

-- Run in each database
\c lastplate_dev
CREATE EXTENSION IF NOT EXISTS postgis;

\c lastplate_test
CREATE EXTENSION IF NOT EXISTS postgis;
```

## Backend Setup

```bash
cd backend

# Copy and configure environment variables
export DB_URL=jdbc:postgresql://localhost:5432/lastplate_dev
export DB_USERNAME=lastplate
export DB_PASSWORD=your_password
export SPRING_PROFILES_ACTIVE=local

# Run the backend
mvn spring-boot:run

# Or run tests
mvn test
```

The backend starts on http://localhost:8080

Health check: http://localhost:8080/api/v1/health

## Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Start the development server
npm run dev

# Or run tests
npm test
```

The frontend starts on http://localhost:5173

## Project Structure

See `.kiro/steering/structure.md` for the full project structure documentation.

## Documentation

- `docs/PRD_LastPlate.md` – Product Requirements
- `docs/SAD_LastPlate.md` – Software Architecture
- `docs/TIP_LastPlate.md` – Technical Implementation Plan
- `docs/Kiro-Specification_LastPlate.md` – Kiro Implementation Guidance

## Licence

MIT – see [LICENSE](LICENSE)
```

**Acceptance criteria:**
- A developer with the prerequisites can follow these instructions to run both applications locally
- Instructions are accurate

---

#### Task C4 – Create CONTRIBUTING.md

**File to create:** `CONTRIBUTING.md` (repository root)

```markdown
# Contributing to Last Plate

## Development Workflow

Last Plate uses a Specification-Driven and Approval-Gated development workflow. See `.kiro/steering/development-workflow.md` for the full process.

**All implementation is managed through Kiro specifications under `.kiro/specs/`.**

## Code Standards

See `.kiro/steering/coding-standards.md` for Java, TypeScript, SQL and naming conventions.

## Git Workflow

- Obtain Product Owner approval before any commit, push or deployment
- Use conventional commit messages (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`)
- Never commit secrets or credentials

## Security

See `.kiro/steering/security.md` for security requirements and the pre-commit checklist.

## Running Tests

```bash
# Backend
cd backend && mvn test

# Frontend
cd frontend && npm test
```
```

**Acceptance criteria:**
- File exists and references the correct steering files

---

### Phase D – Final Verification and Reporting

#### Task D1 – Run complete test suite and report

**Run:**
```bash
cd backend && mvn test
cd frontend && npx vitest run
```

**Report to Product Owner:**
- Backend test results (pass/fail count, any failures)
- Frontend test results (pass/fail count, any failures)
- Flyway migration status
- Both applications running without errors
- Full integration verified (health check visible in browser)

**Acceptance criteria:**
- All backend tests pass
- All frontend tests pass
- No TODO items remaining from earlier tasks

---

#### Task D2 – Verify project structure matches approved design

**Verify:**
- Backend directory structure matches `structure.md`
- Frontend directory structure matches `structure.md`
- All four approved docs remain in `docs/` with original filenames
- `.kiro/steering/` contains all seven steering files
- No secrets or credentials in any committed file
- `.gitignore` covers all required file types

**Acceptance criteria:**
- Checklist above passes
- Product Owner review can proceed

---

## Task Dependency Map

```
A1 → A2 → A3 → A4 → A5 → A6 → A7 → A8 → A9
                                              |
B1 → B2 → B3 → B4 → B5 → B6 → B7 → B8 → B9 → B10
                                              |
                                        C1 (requires A9 + B10)
                                             |
                                        C2 → C3 → C4
                                             |
                                             D1 → D2
```

Backend (Phase A) and Frontend (Phase B) may be initialised in parallel up to their respective final verification tasks (A9 and B10). Integration (Phase C) requires both A9 and B10 to be complete.

---

## Open Item – `.gitignore` Decision

Before Task C2 is executed, the Product Owner must confirm:

**Should `application-local.yml` be gitignored?**

- **Yes (recommended):** Prevents accidental credential commits. Developers supply credentials via environment variables.
- **No:** File is committed as a template with placeholder values. Developers must be careful never to put real credentials in it.

---

*Tasks prepared by Kiro. Waiting for Product Owner approval before implementation begins.*
