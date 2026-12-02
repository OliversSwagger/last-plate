# Contributing to Last Plate

## Development Workflow

Last Plate uses a Specification-Driven and Approval-Gated development workflow.

**All implementation is managed through Kiro specifications under `.kiro/specs/`.**

The process for each specification:
1. Requirements reviewed and approved by the Product Owner
2. Technical design reviewed and approved
3. Implementation tasks reviewed and approved
4. Kiro implements approved tasks
5. Tests pass, manual acceptance testing performed
6. Product Owner reviews and commits

See `.kiro/steering/development-workflow.md` for the full process.

## Code Standards

See `.kiro/steering/coding-standards.md` for Java, TypeScript, SQL and naming conventions.

Key rules:
- No Lombok — use explicit constructors
- YAML for Spring Boot configuration
- Constructor injection for Spring dependencies
- `@MockitoBean` in tests (not `@MockBean`)
- Lambda DSL for Spring Security configuration

## Git Workflow

- Obtain Product Owner approval before any commit, push or deployment
- Use conventional commit messages (`feat:`, `fix:`, `docs:`, `test:`, `refactor:`, `chore:`)
- Never commit secrets, credentials or `.env` files
- Stage specific files; never use `git add .` without reviewing changes

## Security

See `.kiro/steering/security.md` for security requirements and the pre-commit checklist.

**Never commit:**
- Database credentials
- AWS credentials or access keys
- `.env`, `.env.local`, `.env.production`
- `application-local.yml`
- `*.pem`, `*.p12` files

## Running Tests

Development and tests use different databases and different variables. Run the backend tests in a **separate terminal** from the development server, with no development variables set (see `README.md` for the full explanation).

```powershell
# Backend (lastplate_test). TEST_DB_PASSWORD is required and has no default.
cd backend
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
Remove-Item Env:DB_URL, Env:DB_USERNAME, Env:DB_PASSWORD, Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
$env:TEST_DB_PASSWORD = "<password of lastplate_user on lastplate_test>"
mvn test

# Frontend
cd frontend
npm test
```

## Architecture

See `.kiro/steering/architecture.md` and `docs/SAD_LastPlate.md` for architecture decisions.

Changes to architecture, technology choices or approved business rules require explicit Product Owner approval.
