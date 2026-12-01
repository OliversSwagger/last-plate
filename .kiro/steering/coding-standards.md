# Last Plate – Coding Standards

## General Principles

1. **Readability first** – Code is read more often than written
2. **Explicit over implicit** – Make intentions clear
3. **Consistent formatting** – Follow established patterns in the codebase
4. **Meaningful names** – Names should reveal intent
5. **Small, focused units** – One responsibility per function or class
6. **Don't repeat yourself** – Extract common functionality
7. **Fail fast** – Validate inputs early
8. **Test what matters** – Focus tests on business rules and integration points

## Java / Spring Boot Standards

### Naming Conventions

| Element | Convention | Example |
|---|---|---|
| Classes | PascalCase | `FoodListingService` |
| Interfaces | PascalCase | `DonationRepository` |
| Methods | camelCase | `approveDonationRequest` |
| Variables | camelCase | `availableQuantity` |
| Constants | UPPER_SNAKE_CASE | `MAX_IMAGE_SIZE_BYTES` |
| Packages | lowercase, no hyphens | `[namespace].modules.donation` |
| Test classes | ClassName + `Test` | `DonationServiceTest` |

The confirmed Java package namespace will replace `[namespace]` once approved before Spec 00.

### Code Organisation

**Class structure order:**
1. Static fields and constants
2. Instance fields
3. Constructors
4. Public methods
5. Package-private methods
6. Private methods

**Keep classes focused:**
- One clear responsibility per class
- Extract helpers and services when complexity grows
- Avoid large catch-all utility classes

### Constructors and Dependency Injection

**Use explicit constructors. Lombok is not approved.**

```java
public class DonationService {

    private final DonationRepository donationRepository;
    private final QuantityReservationService reservationService;

    public DonationService(
            DonationRepository donationRepository,
            QuantityReservationService reservationService) {
        this.donationRepository = donationRepository;
        this.reservationService = reservationService;
    }
}
```

Use constructor injection for required dependencies. Spring autowires single-constructor classes automatically.

### Method Design

Keep methods short and focused on one responsibility:

```java
public void approveDonationRequest(UUID requestId, UUID approverId) {
    DonationRequest request = findRequestOrThrow(requestId);
    validateApprovalPermission(approverId, request);
    reservationService.reserveQuantity(request.getListingId(), request.getRequestedQuantity());
    request.approve(approverId);
    donationRepository.save(request);
}
```

Validate inputs at the start of a method. Return early when preconditions fail.

### Exception Handling

Use domain-specific exceptions:

```java
public class DonationNotFoundException extends RuntimeException {
    public DonationNotFoundException(UUID donationId) {
        super("Donation not found: " + donationId);
    }
}
```

Do not swallow exceptions silently:

```java
// Correct
try {
    doSomething();
} catch (SpecificException e) {
    log.error("Failed to perform operation: {}", e.getMessage(), e);
    throw new ServiceException("Operation failed", e);
}
```

Handle errors at an appropriate layer. Translate exceptions to meaningful API responses in the global exception handler, not deep within domain logic.

### Bean Validation

Use Bean Validation annotations on request DTOs:

```java
public class CreateFoodListingRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 255, message = "Title must not exceed 255 characters")
    private String title;

    @NotNull(message = "Quantity is required")
    @Positive(message = "Quantity must be a positive number")
    private Integer quantity;

    @NotNull(message = "Category is required")
    private FoodCategory category;

    @NotNull(message = "Collection deadline is required")
    @Future(message = "Collection deadline must be a future date and time")
    private LocalDateTime collectionDeadline;
}
```

Apply `@Valid` on controller method parameters to trigger validation automatically.

### Transactions

Use declarative transaction management:

```java
@Service
public class DonationService {

    @Transactional
    public void approveDonationRequest(UUID requestId, UUID approverId) {
        // All database operations within a single transaction
        // Transaction rolls back on unchecked exception
    }

    @Transactional(readOnly = true)
    public DonationRequest findById(UUID id) {
        return donationRepository.findById(id)
            .orElseThrow(() -> new DonationNotFoundException(id));
    }
}
```

Operations that must be atomic (approval + quantity reservation) must execute within a single `@Transactional` boundary.

### Logging

Use SLF4J. Declare a static logger per class:

```java
private static final Logger log = LoggerFactory.getLogger(DonationService.class);
```

Log at appropriate levels:
- `ERROR` – serious problems requiring attention
- `WARN` – potentially harmful situations
- `INFO` – important milestones in business operations
- `DEBUG` – detailed diagnostic information

**Never log sensitive information:** passwords, tokens, exact personal addresses, private organisation document contents.

Log identifiers, operation names and outcomes; not the content of sensitive fields:

```java
// Correct
log.info("Donation request {} approved by user {}", requestId, approverId);

// Incorrect – do not log tokens or sensitive data
log.info("User authenticated with token {}", accessToken);
```

### Testing

**Use Arrange-Act-Assert:**

```java
@Test
void shouldReserveQuantityWhenRequestApproved() {
    // Arrange
    FoodListing listing = createTestListing(20);
    DonationRequest request = createTestRequest(listing, 10);

    // Act
    service.approveRequest(request.getId(), testApproverId);

    // Assert
    assertThat(listing.getAvailableQuantity()).isEqualTo(10);
    assertThat(request.getStatus()).isEqualTo(DonationStatus.APPROVED);
}
```

**Test naming** – describe the scenario and expected outcome:

```java
void shouldThrowExceptionWhenRequestedQuantityExceedsAvailable()
void shouldNotAllowServiceConsumerToPublishListing()
void shouldReleaseReservedQuantityWhenRequestCancelled()
```

## TypeScript / React Standards

### Naming Conventions

| Element | Convention | Example |
|---|---|---|
| React components | PascalCase | `DonationCard.tsx` |
| Utility files | camelCase | `donationService.ts` |
| Custom hooks | camelCase with `use` prefix | `useDonations.ts` |
| Types and interfaces | PascalCase | `DonationRequest` |
| Constants | UPPER_SNAKE_CASE | `MAX_FILE_SIZE_BYTES` |

### Component Design

Use function components:

```tsx
export function DonationCard({ donation, onRequest }: DonationCardProps) {
    return (
        <div>
            <h3>{donation.title}</h3>
            <p>{donation.description}</p>
        </div>
    );
}
```

Define explicit props interfaces:

```tsx
interface DonationCardProps {
    donation: Donation;
    onRequest?: (id: string) => void;
}
```

Keep components focused on presentation. Extract business logic to custom hooks. Extract repeated UI patterns to child components.

Always handle the three non-happy states:
- **Loading** – Show a loading indicator while data is being fetched
- **Empty** – Show a meaningful message when there is no data
- **Error** – Show a helpful error message; never expose raw error details to users

### Type Safety

Define explicit types for all API responses, domain concepts and component props.

Avoid `any`. When a type is genuinely unknown, use `unknown` and narrow it safely:

```tsx
// Avoid
function process(data: any) { ... }

// Preferred
function process(data: unknown) {
    if (isExpectedShape(data)) {
        // safely access data here
    }
}
```

### API Integration

Centralise all API communication in the `services/api/` layer. Components and hooks must not construct raw HTTP requests directly.

The API base URL and authentication token configuration are part of the service layer and must not be duplicated across feature files.

### Forms and Validation

Frontend form validation improves user experience. It is not a substitute for backend validation.

The specific form library and validation approach will be evaluated and approved per specification. Kiro must not introduce form or validation libraries without explicit approval.

### Styling

Use Tailwind CSS utility classes for all styling. Use `shadcn/ui` components where appropriate.

Avoid inline styles. Keep className logic readable; extract complex conditional class logic to helper functions.

Specific Tailwind configuration details will be established during Spec 00 when the selected version is confirmed.

## SQL and Database Standards

### Migration File Naming

Use sequential versioned names with descriptive suffixes (exact format determined by the confirmed migration tool):

```
V001__create_users_table.sql
V002__create_organisations_table.sql
V003__create_food_listings_table.sql
```

Migrations are version-controlled. Never modify a migration that has already been applied.

### Query Style

Format multi-line SQL for readability:

```sql
SELECT
    fl.id,
    fl.title,
    fl.quantity,
    org.name AS provider_name
FROM food_listings fl
INNER JOIN organisations org ON fl.organisation_id = org.id
WHERE fl.status = 'available'
  AND fl.collection_deadline > CURRENT_TIMESTAMP
ORDER BY fl.created_at DESC
LIMIT 20;
```

### JPA Queries

Use named parameters, not positional parameters:

```java
@Query("SELECT d FROM DonationRequest d WHERE d.organisation.id = :orgId AND d.status = :status")
List<DonationRequest> findByOrganisationAndStatus(
        @Param("orgId") UUID organisationId,
        @Param("status") DonationStatus status);
```

## Documentation Standards

### Code Comments

Comment the reason behind a decision, not the mechanics:

```java
// Reserve quantity before updating request status to prevent concurrent over-allocation
reservationService.reserveQuantity(request.getListingId(), request.getRequestedQuantity());
request.approve(approverId);
```

Use Javadoc on public service methods that represent important business operations:

```java
/**
 * Approves a donation request and reserves the requested quantity.
 *
 * <p>Approval and reservation execute within a single transaction.
 * Throws {@link InsufficientQuantityException} if the available quantity
 * is less than the requested amount.</p>
 *
 * @param requestId  the donation request to approve
 * @param approverId the user approving the request
 */
public void approveDonationRequest(UUID requestId, UUID approverId) { ... }
```

### README and Developer Documentation

Keep the README current with:
- Project description
- Prerequisites
- Local setup instructions
- Running the application
- Running tests
- Environment variable documentation

## Version Control Standards

### Commit Messages

Use conventional commit format:

```
feat(donations): add quantity reservation logic
fix(auth): correct token expiry validation
refactor(listings): extract validation to dedicated service
test(handover): add concurrency tests for confirmation
docs(readme): update local setup instructions
```

Types: `feat`, `fix`, `docs`, `refactor`, `test`, `chore`, `perf`

### Commit Rules

1. Never commit secrets, credentials, tokens or API keys
2. Obtain Product Owner approval before any Git commit, push or deployment
3. Stage and review specific files, not bulk unreviewed changes
4. Write meaningful commit messages that explain the reason for the change
5. Keep commits focused; one logical change per commit

## Code Review Checklist

Before considering code complete:

- [ ] Naming follows conventions
- [ ] Business logic is in the appropriate layer
- [ ] Input validation is present
- [ ] Error handling is appropriate
- [ ] Tests exist and pass
- [ ] No sensitive information is logged
- [ ] Configuration is externalised
- [ ] Documentation is updated where needed
- [ ] No unapproved dependencies introduced
- [ ] Organisation permissions are enforced by the backend

## Authority

These standards support the architecture defined in `SAD_LastPlate.md` v1.1. Apply them consistently. Justified deviations may be discussed with the technical advisor.
