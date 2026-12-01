# Last Plate – Architecture Steering

## Architectural Style

**Modular Monolith with Layered Architecture and Clean Architecture Principles**

## Deployment Model

- One React frontend application
- One Spring Boot backend application (single deployable unit)
- One PostgreSQL database with PostGIS
- AWS-managed services: Cognito, RDS, S3, SES, CloudWatch

Microservices will not be introduced for the MVP.

## Architecture Principles

| Principle | Application |
|---|---|
| Separation of concerns | Frontend, application logic, domain rules and infrastructure remain separate |
| Modular design | Business capabilities grouped into independent modules |
| Dependency direction | Domain and application logic must not depend on infrastructure implementations |
| Single responsibility | Each module owns a defined business capability |
| Explicit boundaries | Modules interact through defined interfaces and application services |
| Simplicity | Avoid unnecessary abstractions, services and dependencies |
| Testability | Business rules testable without requiring AWS or a running database |
| Security by design | Authentication, authorisation and data protection built into the architecture |
| Organisation separation | Organisation platform roles determine which donation operations are permitted |

## High-Level System Architecture

```
Users (Web Browsers)
        |
        v
React Frontend (TypeScript + Vite)
  - User interface and interaction
  - Form validation (UX only)
  - API communication
        |
        +---------------------------+
        |                           |
        v                           v
AWS Cognito                 Spring Boot REST API
(Authentication only)       (Modular Monolith)
                                    |
                   +----------------+----------------+
                   |                |                |
                   v                v                v
              Amazon RDS       Amazon S3        Amazon SES
           (PostgreSQL +      (Images &          (Email)
             PostGIS)         Documents)

                            Amazon CloudWatch
                            (Logs & Monitoring)
```

**The backend owns business rules and data access. The frontend must never be treated as the authority for permissions, organisation approval, donation quantities or workflow status.**

## Authentication and Authorisation

### Authentication

Amazon Cognito is responsible for authentication only:
- User registration and email verification
- Password authentication and recovery
- JWT access token issuance

Cognito is **not** responsible for organisation roles, membership, approval status or application permissions.

### Authorisation

**The application backend is entirely responsible for:**
- Resolving the authenticated application user from the Cognito identity
- Loading the user's organisation membership
- Determining the organisation's platform role (from the application database)
- Checking the organisation's approval and suspension status
- Evaluating the user's assigned permissions for the requested operation
- Preventing access to records outside the user's authorised organisation context

**Rules:**
1. JWT tokens must be validated by the backend on every protected request
2. Cognito authentication does not automatically grant permission to perform organisation-specific operations
3. Organisation roles, membership and permissions are stored and enforced by the application, not derived from Cognito token claims
4. The backend must enforce authorisation at the service layer, not only at the API boundary
5. Frontend restrictions improve user experience but are not security controls
6. A user must not access or modify another organisation's records merely by changing an identifier in an API request

### Authorisation Sequence

For every protected operation, the backend must:

1. Validate the JWT (Spring Security)
2. Resolve the authenticated application user
3. Load the user's organisation membership
4. Verify the organisation's platform role
5. Verify the organisation's approval status
6. Verify the user's assigned permissions for this operation
7. Verify resource ownership (the resource belongs to the user's organisation)
8. Execute the operation if all checks pass; reject with an appropriate error if any check fails

## Backend Module Structure

### Business Modules

| Module | Responsibility |
|---|---|
| **Identity** | Application user context, Cognito identity reference, organisation membership |
| **Organisation** | Organisation profiles, platform roles, verification and approval |
| **Food Listing** | Creation, modification, publication and withdrawal of food donations |
| **Discovery** | Nearby donation searches, filters and location-based queries |
| **Donation** | Donation requests, approval, rejection, reservation and lifecycle |
| **Delivery** | Collection and delivery arrangements, delivery fees |
| **Handover** | Transfer confirmation, actual quantities, discrepancy records |
| **Trust and Safety** | Reports, disputes, suspension, investigation and audit records |
| **Reporting** | Platform statistics and impact reporting |

### Infrastructure Layer

| Component | Responsibility |
|---|---|
| **Security** | Spring Security configuration, JWT validation, authorisation filters |
| **Persistence** | JPA configuration, transaction management |
| **Storage** | S3 integration for images and documents |
| **Email** | SES integration for transactional notifications |
| **Configuration** | Environment-specific application settings |
| **Web** | Global exception handling, API conventions, CORS |

## Module Ownership Rules

1. Each module owns its business responsibilities and data
2. A module must not directly modify another module's database tables
3. Cross-module operations use explicitly defined application services or interfaces
4. Modules operate within one relational database (logical separation, not physical)
5. Module separation represents logical responsibility, not separate deployments

## Organisation Platform Roles

Every organisation registers under exactly one platform role.

**Service Provider:**
- Can publish food listings
- Can approve donation requests
- Can confirm handovers
- Cannot request donations

**Service Consumer:**
- Can discover available food
- Can request donations
- Can confirm handovers
- Cannot publish listings

An organisation profile cannot operate under both roles. The same organisation cannot perform Service Provider and Service Consumer operations through one profile.

## Organisation Membership Model

- Individual users authenticate through their own accounts
- Users must be associated with an organisation to perform organisation-specific operations
- Multiple users may be associated with the same organisation
- The organisation's platform role determines which business operations are permitted
- Each user's assigned permissions further determine what they may do within their organisation
- Organisation approval status gates access to operational activities
- Suspended organisations lose access to restricted operations even if their users can still authenticate

The membership creation and invitation workflow will be defined in Spec 02 and approved before implementation. Kiro must not implement an unapproved membership workflow.

## Data Architecture

### Core Entities

| Entity | Purpose |
|---|---|
| User | Application user profile and Cognito identity reference |
| Organisation | Organisation profile and platform role |
| Organisation Membership | User-organisation association with assigned permissions |
| Organisation Verification | Verification information and approval history |
| Food Listing | Surplus food available for donation |
| Food Listing Image | S3 file metadata and object references |
| Donation Request | Service Consumer request for a food listing |
| Delivery Arrangement | Collection or delivery details and agreed fee |
| Handover | Final transfer record |
| Handover Confirmation | Confirmation records from each party |
| Report | Concerns or incidents |
| Audit Log | Administrative and business events |

This is a logical entity list. Field definitions, relationships, indexes and constraints will be finalised during the relevant specification design phases.

### Geographical Data

- Organisation and food listing locations stored as geographical coordinates
- PostGIS supports proximity searches
- Distinguish between public or approximate locations and exact addresses
- Exact collection addresses exposed only to authorised recipients after request approval

### File Storage

- Food photographs and organisation documents stored in Amazon S3
- Database stores file metadata and object references only
- Uploads must be authenticated, validated and restricted by file type and size
- Private organisation documents must not be publicly accessible

## API Architecture

### Conventions

- Base path: `/api/v1`
- JSON request and response bodies
- HTTP status codes used consistently
- DTOs separate from database entities
- Bean Validation for incoming requests
- Standardised error responses
- Pagination for listing and reporting endpoints
- Authentication required for all protected operations

### Resource Groups

| Resource | Example Endpoint | Purpose |
|---|---|---|
| Organisations | `/api/v1/organisations` | Organisation management |
| Organisation Admin | `/api/v1/admin/organisations` | Organisation approval and review |
| Organisation Members | `/api/v1/organisations/{id}/members` | Manage organisation users |
| Food Listings | `/api/v1/food-listings` | Listing management |
| Discovery | `/api/v1/discovery/food-listings` | Search nearby donations |
| Donation Requests | `/api/v1/donation-requests` | Request management |
| Delivery | `/api/v1/deliveries` | Delivery coordination |
| Handovers | `/api/v1/handovers` | Transfer confirmation |
| Reports | `/api/v1/reports` | Incident reporting |
| Administration | `/api/v1/admin` | Administrative operations |
| Impact Reporting | `/api/v1/reports/impact` | Platform statistics |

All organisation-specific endpoints must verify that the authenticated user is authorised to act on behalf of the requested organisation.

## Critical Business Workflows

### Quantity Reservation

**Problem:** Prevent concurrent over-allocation of food quantities.

**Requirement:** Approving a request and reserving its quantity must occur within a single database transaction. The implementation must use appropriate database locking or an atomic conditional update to prevent concurrent over-allocation.

Concurrency tests are mandatory for this workflow.

### Handover Confirmation

Both parties must confirm the transfer. Actual quantity transferred must be recorded. A donation must not be marked complete until the required confirmations are recorded. Discrepancies must be flagged for investigation.

### Organisation Approval

Both Service Providers and Service Consumers require administrator approval before performing operational activities. Approval status is checked by the backend. Suspended organisations lose operational access.

### Email Notifications

Notification intent must be recorded after a business transaction has successfully committed. Email delivery failures must not reverse a successfully committed business transaction. Retry and failure handling are managed separately from the core business operation.

## Explicitly Prohibited

The following must not be introduced without explicit Product Owner approval:

- Microservices
- Kubernetes
- Kafka
- Redis
- Elasticsearch
- Python backend
- AI/LLM integrations
- In-platform chat
- Integrated payment processing
- Independent individual food-provider accounts

## Future Evolution

The architecture is designed to allow future expansion without premature implementation:

- Multiple branches or locations per organisation
- Volunteer driver coordination
- Integrated payment processing
- Advanced geographical discovery
- External organisation registry integrations
- Food safety compliance workflows
- Mobile applications
- Selective extraction of modules into independent services

These are not commitments for the current MVP.

## Authority

The Software Architecture Document (`SAD_LastPlate.md` v1.1) is the definitive source for architectural decisions. This steering file summarises key architectural direction for Kiro's reference.

Architectural changes require `SAD_LastPlate.md` review and explicit Product Owner approval.
