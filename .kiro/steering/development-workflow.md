# Last Plate – Development Workflow

## Workflow Overview

Last Plate uses a **Specification-Driven and Approval-Gated** development workflow.

Each major feature is managed through a Kiro Feature Specification with three phases:

1. **Requirements** – What needs to be built
2. **Design** – How it will be built
3. **Tasks** – Step-by-step implementation plan

**Every phase requires explicit Product Owner approval before proceeding to the next.**

## Document Authority

| Document | Authority |
|---|---|
| `PRD_LastPlate.md` v1.1 | Product requirements |
| `SAD_LastPlate.md` v1.1 | Architecture and technology decisions |
| `TIP_LastPlate.md` v1.1 | Implementation sequence and delivery controls |
| `Kiro-Specification_LastPlate.md` v1.1 | Kiro operating rules and specification management |

If Kiro identifies a conflict between documents:

1. Stop the affected implementation task
2. Identify the conflicting requirements
3. Explain the impact
4. Recommend a resolution
5. Wait for Product Owner approval before proceeding

Kiro must not independently resolve conflicts by choosing whichever option is easier to implement.

## Kiro Specification Process

### Phase 1 – Requirements

Kiro must:
- Review the relevant PRD requirements
- Identify functional and non-functional requirements
- Define user stories and acceptance criteria
- Identify dependencies on other specifications or approved decisions
- Identify ambiguities, missing information and open questions
- Identify business rules and constraints
- Identify permissions and organisation-role restrictions

**Output:** `requirements.md`

**Approval gate:** Product Owner reviews and approves requirements before design begins.

### Phase 2 – Design

Kiro must:
- Follow the accepted SAD and not redesign the approved architecture
- Identify affected modules, entities and API contracts
- Describe business workflows and state transitions
- Identify security and authorisation implications
- Identify transactional requirements
- Define data validation requirements
- Define testing requirements
- Identify any proposed changes to existing architecture or data structures

**Output:** `design.md`

**Approval gate:** Product Owner reviews and approves design before task creation.

### Phase 3 – Tasks

Kiro must:
- Break work into small, independent implementation tasks
- Identify task dependencies
- Identify affected files and modules where possible
- Include test implementation tasks
- Include documentation update tasks
- Define expected outcomes for each task
- Identify any manual configuration or AWS setup required

**Output:** `tasks.md`

**Approval gate:** Product Owner reviews and approves tasks before execution begins.

### Phase 4 – Implementation

After task approval:
- Kiro implements approved tasks one at a time
- Tests are written alongside functionality
- Files created or modified are reported
- Tests executed and their outcomes are reported
- Unresolved issues are reported, not hidden
- Documentation is updated when behaviour or configuration changes

## Specification Completion Criteria

A specification is not complete because all tasks are marked done.

Completion requires:
- Acceptance criteria satisfied
- Automated tests passing
- Manual acceptance testing completed
- No unresolved critical defects
- Documentation updated
- Changes reviewed and committed
- Product Owner acceptance

Incomplete work must be explicitly recorded as incomplete and must not be represented as done.

## Implementation Milestones

Specifications must be implemented in this order. Each depends on the one before it unless otherwise noted.

| ID | Specification | Priority | Dependencies |
|---|---|---|---|
| 00 | Project Foundation | P0 | None |
| 01 | Authentication and Security | P0 | 00 |
| 02 | Organisation Management and Membership | P0 | 01 |
| 03 | Food Listing Management | P0 | 02 |
| 04 | Food Discovery | P0 | 03 |
| 05 | Donation Management | P0 | 03, 04 |
| 06 | Delivery and Handover | P0 | 05 |
| 07 | Administration and Reporting | P0/P1 | 02, 05, 06 |
| 08 | Notifications and Release | P0 | All core modules |

Specification 07 priority: administration and trust management (P0); enhanced dashboard and reporting (P1).

The final specification boundaries may be adjusted if a better implementation sequence is identified. Adjustments must remain consistent with the approved PRD and SAD and must be reviewed before adoption.

## Approval Authority

**Product Owner has final authority over:**
- Product decisions
- Requirements approval
- Architecture approval
- Implementation milestone approval
- Reviewing significant technical decisions
- Accepting completed functionality
- Final release approval

**Kiro must obtain Product Owner approval before:**
- Any Git commit to any branch
- Any Git push to any branch
- Any deployment to any environment

**Technical Advisor supports:**
- Requirements clarification
- Architectural review
- Specification review
- Implementation quality assurance

**Kiro may recommend improvements but must not silently change approved decisions.**

## Kiro Operating Rules

### Kiro must

1. Read relevant steering files before implementing functionality
2. Review the existing project structure before creating new files
3. Follow the approved PRD, SAD and TIP
4. Prefer straightforward implementations over unnecessary abstractions
5. Keep changes focused on the current approved specification
6. Write tests alongside functionality
7. Update documentation when behaviour or configuration changes
8. Report files created or modified
9. Report tests executed and their results
10. Report unresolved issues rather than concealing them

### Kiro must not

1. Begin implementation before requirements, design and tasks are approved
2. Change approved product requirements without approval
3. Change the approved architecture without approval
4. Introduce prohibited technologies
5. Duplicate existing functionality
6. Mark tasks complete merely because code has been generated
7. Claim tests passed if they were not executed
8. Remove or weaken tests to make builds pass
9. Implement optional features before core P0 functionality is complete
10. Silently change business rules or authorisation logic
11. Invent unapproved business workflows (e.g., membership invitation process)
12. Treat a proposed improvement as an approved requirement
13. Commit, push or deploy without explicit Product Owner approval

### When Kiro must ask for guidance

Kiro must stop and request Product Owner review when encountering:
- Conflicting requirements between approved documents
- Ambiguous business rules that affect implementation decisions
- Missing information required to complete a task
- Architectural decisions that would deviate from SAD
- Security concerns
- Data model changes affecting multiple modules
- Failure of critical tests
- Deployment blockers
- Budget or timeline concerns
- Reaching a defined approval gate

## Approval Gates

| Gate | Required review |
|---|---|
| G1 | Steering files and project instructions |
| G2 | Repository structure and project scaffolding |
| G3 | Authentication and security design |
| G4 | Organisation, membership and database entity design |
| G5 | Donation reservation and cancellation logic |
| G6 | Delivery and handover workflow |
| G7 | AWS infrastructure and deployment plan |
| G8 | Final end-to-end acceptance testing |

Approval to proceed with one specification does not automatically approve changes outside that specification.

## Open Decisions

The following decisions must be confirmed before or during the relevant specification. They are **not approved yet**.

| Decision | Recommendation | Required before |
|---|---|---|
| Java package namespace | `za.co.y2ih.lastplate` (provisional) | Spec 00 |
| Spring Boot version | Latest stable version compatible with Java 21 | Spec 00 |
| Database migration tool | Flyway | Spec 00 |
| Frontend package manager | npm | Spec 00 |
| Backend hosting service | AWS App Runner | Spec 08 |
| Frontend hosting service | AWS Amplify Hosting | Spec 08 |
| Additional frontend libraries | Identify and approve per specification | Per specification |
| Cancellation and reservation-release rules | To be defined in Spec 05 requirements | Spec 05 |
| Delivery-fee agreement workflow | To be defined in Spec 05 or 06 | Spec 05 or 06 |

Recommendations are provided for consideration only. The Product Owner retains final decision-making authority.

## Parallel Development

Parallel work is permitted when tasks are genuinely independent.

Safe to run in parallel:
- Independent frontend components within a completed API contract
- Independent unit test suites for separate modules
- Documentation updates
- Separate modules with stable, agreed API contracts

Must not be parallelised:
- Changes to shared architecture
- Changes to shared database schemas
- Simultaneous modification of the same API contract

Parallel implementation must not bypass requirements, design and task approval.

## Git Workflow

### Commit Rules

1. Never commit secrets, credentials, tokens, API keys or AWS configuration
2. Obtain Product Owner approval before any Git commit, push or deployment to any branch or environment
3. Stage specific files and review changes before committing
4. Write meaningful commit messages that explain the reason for the change
5. Keep commits focused; one logical change per commit

### Commit Message Format

Use conventional commit format:

```
<type>(<scope>): <description>
```

Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`

Examples:
```
feat(donations): add quantity reservation logic
fix(auth): correct token expiry validation
test(handover): add concurrency tests for confirmation
docs(readme): update local development setup
```

### Pre-Commit Checklist

- [ ] Code builds successfully
- [ ] Relevant tests pass
- [ ] No secrets or credentials in staged files
- [ ] `.gitignore` updated for any new file types
- [ ] Commit message follows conventions
- [ ] Product Owner approval obtained

## Testing Workflow

### Test Requirements

Write tests alongside implementation. Do not defer test writing to the end of a specification.

**Critical scenarios requiring tests for every relevant specification:**
- Organisation platform role enforcement
- Organisation approval and suspension restrictions
- Quantity reservation concurrency
- Cross-organisation data access prevention
- Exact address privacy rules
- Delivery fee agreement rules
- Handover confirmation requirements

### Test Failure Response

When tests fail:
1. Do not ignore, skip or comment out the test
2. Do not weaken assertions to force a pass
3. Investigate the root cause
4. Fix the code or the test, whichever is incorrect
5. Re-run to verify the fix
6. Add a regression test when fixing a defect

### Running Tests

```bash
# Backend unit and integration tests
cd backend
mvn test

# Frontend component tests
cd frontend
npm test

# End-to-end tests (after application is running)
npm run test:e2e
```

Before completing any specification, run the full test suite and report the results.

## Definition of Done

A feature is considered complete only when:

1. Satisfies the approved requirements
2. Follows the accepted architecture
3. Backend validation is implemented
4. Security and permission checks are implemented and backend-enforced
5. Relevant automated tests pass
6. Error conditions are handled appropriately
7. Frontend is integrated with the actual backend
8. Feature has been manually tested
9. Relevant documentation is updated
10. Changes have been reviewed and approved by the Product Owner
11. Approved changes are committed to Git

## MVP Release Criteria

The MVP must demonstrate this complete journey end-to-end:

1. Individual user registers and verifies email
2. User establishes organisation association with the chosen platform role
3. Organisation submits verification information
4. Administrator approves organisation
5. Authorised Service Provider user creates a food donation listing
6. Approved Service Consumer discovers the listing
7. Service Consumer submits a donation request
8. Service Provider approves the request
9. Approved quantities are reserved correctly (concurrency protected)
10. Both parties agree on collection or delivery arrangements
11. Where a delivery fee applies, the Service Consumer explicitly accepts it
12. Food is handed over
13. Both parties confirm the handover
14. Platform records the completed donation
15. Platform reflects the activity in impact reporting

The demonstration must use actual application workflows. Static screens or simulated backend responses are not acceptable as evidence of working functionality.

## Credit Management

Kiro credit allocation: 4,000 credits.

Conservation rules:
1. Use focused, specific prompts
2. Do not regenerate approved documents unnecessarily
3. Reuse existing project context
4. Avoid unnecessary parallel agents
5. Review generated work before requesting extensive revisions
6. Prioritise P0 functionality
7. Monitor actual credit consumption
8. Do not sacrifice correctness or testing to conserve credits

## Competition Deliverables

Required for the Kiroween 2026 submission:

- Public GitHub repository
- MIT licence committed
- `.kiro/` directory committed
- Working application URL accessible during judging
- README with setup and usage instructions
- Demonstration accounts and credentials
- Demonstration video under three minutes
- Accurate description of Kiro's contribution

## Authority

This workflow implements the development approach defined in `TIP_LastPlate.md` v1.1 and `Kiro-Specification_LastPlate.md` v1.1. Workflow changes that bypass essential quality gates or approval requirements are not permitted.
