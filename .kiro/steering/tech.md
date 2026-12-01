# Last Plate – Technology Stack

## Approved Technologies

The following technology stack is **approved and mandatory** for the Last Plate MVP. Do not introduce alternatives without explicit Product Owner approval.

## Frontend

| Technology | Purpose |
|---|---|
| React | UI framework |
| TypeScript | Type safety |
| Vite | Build tooling and development server |
| Tailwind CSS | Styling |
| shadcn/ui | Component library |
| React Router | Frontend routing |
| TanStack Query | API state and server-state management |

Specific versions will be confirmed and recorded in the project's `package.json` during Spec 00.

**Additional frontend libraries** (such as form libraries, validation libraries, HTTP clients, etc.) must be evaluated and approved before adoption. Kiro may recommend suitable libraries during specification design phases, but must not introduce them without approval.

**Package manager:** To be confirmed before Spec 00. Recommendation: npm.

## Backend

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot | Application framework |
| Spring Web | REST API endpoints |
| Spring Security | API security and JWT validation |
| Spring Data JPA | Database persistence |
| Hibernate | ORM (via Spring Data JPA) |
| Maven | Build and dependency management |
| Bean Validation | Request validation |
| JUnit 5 | Unit and integration testing |
| Mockito | Test mocking |

**Spring Boot version:** To be confirmed before Spec 00. Must be validated for compatibility with Java 21 and all approved dependencies before adoption.

**Configuration format:** YAML (not properties files)

**Lombok:** NOT APPROVED – Use explicit constructors and methods

## Database

| Technology | Purpose |
|---|---|
| PostgreSQL | Relational database |
| PostGIS | Geographical queries |
| Migration tool | Version-controlled schema migrations |

**Migration tool:** To be confirmed before Spec 00. Recommendation: Flyway (SQL-based, straightforward Spring Boot integration). Liquibase is an alternative. One tool must be chosen and used consistently.

## AWS Services

| Service | Purpose |
|---|---|
| Amazon Cognito | User authentication and JWT token issuance |
| Amazon RDS | Managed PostgreSQL hosting |
| Amazon S3 | Image and document storage |
| Amazon SES | Transactional email notifications |
| Amazon CloudWatch | Application logs and monitoring |
| Application hosting | Backend and frontend hosting (to be confirmed) |

**Backend hosting:** To be confirmed before Spec 08. AWS App Runner and AWS Elastic Beanstalk are candidates. Selection requires validation of compatibility, cost and deployment simplicity.

**Frontend hosting:** To be confirmed before Spec 08. AWS Amplify Hosting and S3 + CloudFront are candidates.

AWS services must be configured with appropriate permissions, environment-specific settings and cost controls. Validate costs and service quotas before provisioning production infrastructure.

## Testing

| Technology | Purpose |
|---|---|
| JUnit 5 | Backend unit and integration tests |
| Mockito | Backend mocking |
| Spring Boot Test | Backend integration testing |
| React Testing Library | Frontend component tests |
| Playwright | End-to-end tests |

## Development Tools

- Git for version control
- GitHub for repository hosting
- Kiro IDE for AI-assisted development

## Explicitly Prohibited Technologies

The following are **NOT APPROVED** for the MVP without explicit authorisation:

- Microservices
- Kubernetes
- Kafka
- Redis
- Elasticsearch
- Python backend
- AI/LLM integrations
- Lombok
- In-platform messaging systems
- Integrated payment processors

Introducing any prohibited technology requires Product Owner approval, an explicit architectural justification and a `SAD_LastPlate.md` update.

## Dependency Management Rules

- Record exact or bounded versions in `pom.xml` and `package.json`
- Prefer well-known, actively maintained packages
- Avoid unnecessary dependencies
- Keep dependencies current with security patches
- Document the purpose of any non-obvious dependency
- Do not introduce transitive dependencies beyond what the approved stack requires

## Configuration Management

- Separate configuration per environment (local, test, production)
- Never commit secrets or credentials to Git
- Use environment variables for sensitive configuration
- Use AWS Secrets Manager for production secrets (or equivalent secure mechanism)
- YAML for Spring Boot application configuration
- `.env.example` committed as a template; actual `.env` files gitignored

## Decisions Pending Product Owner Confirmation

The following must be resolved before or during the relevant specification. They are not approved yet.

| Decision | Recommendation | Required before |
|---|---|---|
| Spring Boot version | Latest stable version compatible with Java 21 | Spec 00 |
| Database migration tool | Flyway | Spec 00 |
| Frontend package manager | npm | Spec 00 |
| Java package namespace | `za.co.y2ih.lastplate` (provisional) | Spec 00 |
| Backend hosting service | AWS App Runner | Spec 08 |
| Frontend hosting service | AWS Amplify Hosting | Spec 08 |
| Additional frontend libraries | Identify and approve per specification | Per specification |

## Technology Authority

The Software Architecture Document (`SAD_LastPlate.md` v1.1) is the definitive source for technology and architecture decisions. This steering file summarises the approved stack for Kiro's reference.

Technology changes require `SAD_LastPlate.md` review and explicit Product Owner approval.
