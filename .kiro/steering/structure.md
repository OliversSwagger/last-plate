# Last Plate – Project Structure

## Repository Organisation

Last Plate uses a monorepo containing frontend, backend, documentation and Kiro configuration in one Git repository.

## Root Directory

```
last-plate/
├── .kiro/                     # Kiro configuration (committed to Git)
│   ├── steering/
│   ├── specs/
│   └── hooks/
├── frontend/                  # React application (created in Spec 00)
├── backend/                   # Spring Boot application (created in Spec 00)
├── docs/                      # Project documentation
│   ├── PRD_LastPlate.md
│   ├── SAD_LastPlate.md
│   ├── TIP_LastPlate.md
│   └── Kiro-Specification_LastPlate.md
├── scripts/                   # Utility scripts (created as needed)
├── .gitignore
├── LICENSE
├── README.md
└── CONTRIBUTING.md
```

**Documentation files must keep their original filenames.** Do not rename, move or duplicate the four approved documents.

## Frontend Structure

```
frontend/
├── public/                    # Static assets
├── src/
│   ├── app/                   # Application initialisation
│   │   ├── App.tsx
│   │   ├── router.tsx
│   │   └── providers.tsx
│   ├── components/            # Shared components
│   │   ├── layout/            # Layout components
│   │   ├── common/            # Reusable common components
│   │   └── ui/                # shadcn/ui components
│   ├── features/              # Feature-based modules
│   │   ├── authentication/
│   │   ├── organisations/
│   │   ├── donations/
│   │   ├── discovery/
│   │   ├── requests/
│   │   ├── handovers/
│   │   ├── administration/
│   │   └── reporting/
│   ├── services/              # API and authentication services
│   │   ├── api/
│   │   └── auth/
│   ├── hooks/                 # Shared custom React hooks
│   ├── types/                 # TypeScript type definitions
│   ├── lib/                   # Utilities and helpers
│   ├── styles/                # Global styles
│   └── main.tsx               # Application entry point
├── package.json
├── vite.config.ts
├── tsconfig.json
└── .env.example
```

**Principles:**
- Organised by business feature, not by technical layer
- Shared components live in `components/`
- Feature-specific components live inside the relevant feature directory
- API calls centralised in `services/`

## Backend Structure

```
backend/
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── [namespace]/lastplate/
│   │   │       ├── LastPlateApplication.java
│   │   │       ├── modules/
│   │   │       │   ├── identity/
│   │   │       │   ├── organisation/
│   │   │       │   ├── foodlisting/
│   │   │       │   ├── discovery/
│   │   │       │   ├── donation/
│   │   │       │   ├── delivery/
│   │   │       │   ├── handover/
│   │   │       │   ├── trustandsafety/
│   │   │       │   └── reporting/
│   │   │       └── infrastructure/
│   │   │           ├── security/
│   │   │           ├── persistence/
│   │   │           ├── storage/
│   │   │           ├── email/
│   │   │           ├── configuration/
│   │   │           └── web/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-local.yml
│   │       ├── application-test.yml
│   │       └── db/
│   │           └── migration/
│   └── test/
│       └── java/
│           └── [namespace]/lastplate/
├── pom.xml
└── .mvn/
```

**Package namespace:** The provisional namespace is `za.co.y2ih.lastplate`. This must be confirmed before project initialisation. The placeholder `[namespace]` above will be replaced once confirmed.

## Module Internal Structure

Where layered separation is needed within a module:

```
[module]/
├── application/
│   ├── port/
│   │   ├── in/
│   │   └── out/
│   └── service/
├── domain/
│   ├── model/
│   ├── service/
│   └── exception/
└── infrastructure/
    ├── persistence/
    └── web/
```

Not every module requires every layer. Kiro must not create empty or unused directories.

Interfaces should be introduced at meaningful architectural boundaries (persistence, external services, use-case contracts). Do not create an interface for every class.

## Module Responsibilities

| Module | Owns |
|---|---|
| **identity** | Application user accounts, Cognito identity reference, organisation membership |
| **organisation** | Organisation profiles, platform roles, verification, approval status |
| **foodlisting** | Food donation listings, publication, withdrawal |
| **discovery** | Food search, geographical queries, filtering |
| **donation** | Donation requests, approval, quantity reservation |
| **delivery** | Collection and delivery arrangements, delivery fees |
| **handover** | Transfer confirmation, actual quantities, discrepancy records |
| **trustandsafety** | Reports, disputes, suspension, audit logs |
| **reporting** | Platform statistics, impact reporting |

**Module ownership rules:**
- Modules own their data and business logic
- Cross-module data access through explicitly defined application services
- No direct manipulation of another module's database tables
- Module separation is logical (one database, one deployable application)

## Kiro Configuration

```
.kiro/
├── steering/
│   ├── product.md
│   ├── tech.md
│   ├── structure.md
│   ├── architecture.md
│   ├── coding-standards.md
│   ├── security.md
│   └── development-workflow.md
├── specs/
│   ├── 00-project-foundation/
│   ├── 01-authentication-and-security/
│   ├── 02-organisation-management/
│   ├── 03-food-listing-management/
│   ├── 04-food-discovery/
│   ├── 05-donation-management/
│   ├── 06-delivery-and-handover/
│   ├── 07-administration-and-reporting/
│   └── 08-notifications-and-release/
└── hooks/
```

The `.kiro/` directory must be committed to the repository. Kiro may generate additional metadata files required by its own workflow; these must be preserved.

## Documentation

The four approved project documents live in `docs/` with their original filenames:

```
docs/
├── PRD_LastPlate.md
├── SAD_LastPlate.md
├── TIP_LastPlate.md
└── Kiro-Specification_LastPlate.md
```

Do not rename, move or duplicate these files.

Subdirectories under `docs/` may be created if a specific need is identified, but must not be created pre-emptively.

## Naming Conventions

| Element | Convention | Example |
|---|---|---|
| Directories | lowercase-with-hyphens | `food-listing` |
| Java packages | lowercase, no hyphens | `[namespace].modules.donation` |
| Java classes | PascalCase | `FoodListingService` |
| Java test classes | PascalCase + `Test` suffix | `FoodListingServiceTest` |
| TypeScript component files | PascalCase | `DonationCard.tsx` |
| TypeScript utility files | camelCase | `donationService.ts` |
| Configuration files | lowercase-with-hyphens | `application-local.yml` |

## gitignore Coverage

The `.gitignore` must cover:

**Build output:** `target/`, `dist/`, `build/`
**Dependencies:** `node_modules/`
**IDE files:** `.idea/`, `.vscode/`, `*.iml`
**Environment files:** `.env`, `.env.local`, `.env.production`
**OS files:** `.DS_Store`, `Thumbs.db`
**Logs:** `*.log`
**Test reports:** `surefire-reports/`, `coverage/`

**Must be committed:**
- `.kiro/` configuration
- `package.json`, `pom.xml`
- `.env.example` templates
- Database migration files

## Authority

This structure follows the architecture defined in `SAD_LastPlate.md` v1.1 and the implementation guidance in `TIP_LastPlate.md` v1.1. Changes to module boundaries or structural organisation require architecture review and Product Owner approval.
