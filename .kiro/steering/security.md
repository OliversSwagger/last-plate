# Last Plate – Security Steering

## Security Principles

1. **Defense in depth** – Multiple independent layers of security
2. **Least privilege** – Grant only the minimum necessary permissions
3. **Fail securely** – Default deny; require explicit grant
4. **Secure by design** – Security built in from the beginning
5. **Privacy by design** – Collect and expose only the minimum necessary data
6. **Auditability** – Track and preserve records of important actions
7. **Trust boundaries** – Validate and enforce at every system boundary

## Authentication

### Cognito Responsibilities

Amazon Cognito is responsible for:
- User registration and email verification
- Password authentication and recovery
- JWT access token issuance and signing

**Cognito is not responsible for:**
- Organisation membership
- Organisation platform roles (Service Provider / Service Consumer)
- Organisation approval status
- Application permissions
- Administrator identity or permissions

### Application Responsibilities

The Last Plate backend is responsible for all application-level authorisation:

1. Validating the Cognito-issued JWT on every protected request
2. Resolving the authenticated application user from the Cognito identity reference
3. Loading the user's organisation membership
4. Determining the organisation's platform role (from the application database)
5. Checking the organisation's approval and suspension status
6. Evaluating the user's assigned permissions for the requested operation
7. Rejecting requests that fail any of these checks

Organisation roles, membership and application permissions must be sourced from the application database, not from Cognito token claims.

### Token Validation Rules

- Validate the JWT signature against the Cognito JWKS endpoint
- Validate token expiry
- Validate the audience and issuer claims
- Reject requests with missing, malformed or expired tokens
- Never use token claims as the source of organisation-level authorisation

## Authorisation

### Organisation-Based Access Control

Every protected operation must pass all of the following checks before execution:

1. **Authentication** – User is authenticated and token is valid
2. **User resolution** – Authenticated identity resolves to an application user
3. **Organisation membership** – User is associated with an organisation
4. **Organisation approval** – Organisation is in an approved state
5. **Platform role** – Organisation has the required platform role for this operation
6. **User permission** – User's assigned permissions allow this operation
7. **Resource ownership** – The resource belongs to the user's organisation

If any check fails, the operation must be rejected. The error response must not expose which specific check failed in a way that aids enumeration or privilege escalation.

The specific implementation approach for authorisation checks will be agreed during each specification's design phase before implementation.

### Role Restrictions

These restrictions must be enforced by the backend:

| Restriction | Rule |
|---|---|
| Publishing listings | Service Provider organisations only |
| Requesting donations | Service Consumer organisations only |
| Approving requests | Service Provider (listing owner) only |
| Organisation approval | Administrator only |
| Account suspension | Administrator only |
| Investigating reports | Administrator only |

Frontend navigation and UI controls may reflect these restrictions for usability purposes, but must never be relied upon as the enforcement mechanism.

### Cross-Organisation Access Prevention

A user must not be able to access or modify records belonging to another organisation, even if they know the identifier.

- Verify the resource belongs to the authenticated user's organisation
- Never rely solely on a client-supplied identifier to determine ownership
- Apply ownership checks in the service layer, not only in a query predicate

## Input Validation

Validate all incoming data at the backend, regardless of frontend validation:

- Use Bean Validation (`@Valid`, `@NotNull`, `@NotBlank`, `@Size`, `@Positive`, etc.) on request DTOs
- Apply domain-level validation in service classes for business rules
- Reject and return an informative error response for invalid inputs
- Never trust quantities, identifiers or status values supplied by the client without verification against backend state

Frontend validation improves user experience only. It is not a security control.

## Data Protection

### Sensitive Data

Do not log:
- Passwords or password hashes
- Authentication tokens
- Exact personal addresses or location coordinates
- Private organisation document contents
- Any information that could enable identity theft or location exposure

Log identifiers, operation names and outcomes; not the content of sensitive fields.

### Exact Address Disclosure

Exact collection addresses are private until a donation request reaches the approved stage.

**Rules:**
- Store exact address separately from public or approximate location
- Never include exact address in public discovery results
- Expose exact address only to the authorised Service Consumer after request approval
- Verify authorisation before including exact address in any API response

### File Upload Security

File uploads to S3 must be:
- Authenticated (require a valid session)
- Validated for content type (allow only expected image and document types)
- Validated for file size (apply a maximum size limit)
- Stored with private access by default

Organisation documents must not be publicly accessible. Use pre-signed URLs with appropriate expiry when serving private files.

## Database Security

### Parameterised Queries

All database queries must use parameterised statements. Never construct query strings by concatenating user-supplied values.

Spring Data JPA, JPQL named parameters and Spring Data repository query methods enforce parameterisation correctly when used as intended. Use them consistently.

### Database Credentials

- Never commit database credentials to Git
- Use environment variables for local development credentials
- Use AWS Secrets Manager (or equivalent) for production credentials
- Use separate credentials per environment
- Apply least-privilege database permissions per application role

## AWS Security

### IAM Principles

1. Apply least-privilege IAM permissions to every role and policy
2. Use IAM roles and instance profiles; avoid long-lived access keys where possible
3. Never hardcode AWS credentials in application code or configuration files
4. Never commit AWS credentials to Git
5. Use separate IAM roles per service component

### S3 Configuration

- Buckets must have public access blocked by default
- Food photographs may be served via pre-signed URLs
- Organisation documents must remain private and require pre-signed URL generation with short expiry
- Apply bucket policies that deny access from outside the application's AWS account

### Cognito Configuration

- Configure strong password policies
- Enable email verification
- Use HTTPS callback URLs only
- Configure appropriate token expiry (validate for the production environment)
- Restrict allowed OAuth flows to those required

## Transport Security

### Production Requirements

1. All traffic over HTTPS; HTTP must redirect to HTTPS
2. TLS 1.2 minimum
3. Valid SSL certificate from a trusted authority
4. HSTS header enabled
5. Secure cookie attributes applied where cookies are used

### CORS

CORS must be configured to allow requests only from the approved frontend origin.

Do not allow wildcard origins in production. The allowed origins list must be managed through environment configuration, not hardcoded.

## Audit Logging

### Events to Audit

Record the following in the audit log with actor, target, action and timestamp:

- Organisation approval, rejection and additional-information decisions
- Organisation suspension and reactivation
- Donation request approvals and rejections
- Handover confirmations
- Administrative actions
- Permission violations or access denial events

### Audit Log Integrity

- Audit records must not be directly modifiable through normal application flows
- Sensitive content must not be stored in audit log entries; store identifiers and action descriptions

## Error Handling

### Secure Error Responses

Error responses must not expose internal implementation details, stack traces, database errors or configuration values.

Provide a consistent error response structure:
- A stable, machine-readable error code
- A human-readable message appropriate for the user
- A timestamp and optional request correlation identifier

Log the full technical detail server-side at ERROR level. Return only the safe summary to the client.

### HTTP Status Code Usage

Use status codes consistently:
- `400 Bad Request` – Invalid or missing input
- `401 Unauthorized` – Authentication required or token invalid
- `403 Forbidden` – Authenticated but not permitted
- `404 Not Found` – Resource does not exist or is not accessible to this user
- `409 Conflict` – State conflict (e.g., quantity no longer available)
- `500 Internal Server Error` – Unexpected server-side error

Do not distinguish between "not found" and "forbidden" in ways that allow callers to enumerate records they should not know exist.

## Quantity Reservation and Concurrency

Over-allocation of food quantities is a critical correctness and trust risk.

The backend must prevent two Service Consumers from simultaneously reserving more than the available quantity.

**Requirements:**
- Approval and quantity reservation must execute within a single database transaction
- Use database-level locking or an atomic conditional update to protect against concurrent modification
- Write concurrency tests that demonstrate simultaneous requests cannot both succeed when only one quantity is available

The specific implementation approach (pessimistic locking, optimistic locking, conditional update) will be determined during Spec 05 design and must be reviewed before implementation.

## Secrets Management

### Environment Configuration

Sensitive configuration values must be provided through environment variables or a secure secrets service. They must never appear in source code, committed configuration files or application logs.

Values requiring secure management:
- Database connection string, username and password
- AWS region and service configuration
- Cognito user pool ID and client ID
- S3 bucket name
- SES configuration
- Application secrets or signing keys

Provide `.env.example` files as templates with placeholder values. The actual `.env` files must be gitignored.

### Critical `.gitignore` Entries

```
.env
.env.local
.env.production
*.pem
*.p12
```

Verify `.gitignore` is correctly configured before committing any configuration files.

## Security Checklist

Before completing any specification:

- [ ] All protected endpoints require authentication
- [ ] Organisation membership and roles enforced in the service layer
- [ ] Exact addresses not exposed in public search results
- [ ] File uploads validated for type and size
- [ ] S3 objects private by default
- [ ] Database queries use parameterised statements
- [ ] Secrets not committed to Git
- [ ] Error responses do not expose internals
- [ ] Audit records created for required events
- [ ] Concurrency protection in place for quantity reservation
- [ ] Sensitive information not present in application logs

## Authority

These security controls implement the security architecture defined in `SAD_LastPlate.md` v1.1. Any deviation from these controls requires explicit review and Product Owner approval.

Security concerns identified during implementation must be reported immediately.
