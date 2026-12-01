# Last Plate – Product Steering

## Product Identity

**Name:** Last Plate
**Version:** 1.0 MVP
**Initiative:** Y2iH – Year To Improve Humanity
**Competition:** Kiroween 2026

## Product Vision

Last Plate is a food rescue platform connecting organisations with surplus edible food to soup kitchens and community feeding organisations that need it.

Service Providers publish available surplus food. Service Consumers discover nearby donations, request suitable quantities and arrange collection or delivery.

The objective is to reduce edible food waste while making surplus food more accessible to organisations feeding people in need.

## User Personas

### Service Provider Organisations

Organisations with suitable surplus edible food that they wish to make available to other organisations.

Examples: restaurants, supermarkets, bakeries, hotels, caterers, farms, food manufacturers and distributors.

Key capabilities:
- Register and manage a Service Provider organisation profile
- Publish surplus food donations
- Specify quantities, deadlines and collection arrangements
- Review incoming donation requests
- Approve or reject requests
- Confirm completed handovers
- Manage users associated with their organisation

### Service Consumer Organisations

Organisations that receive food donations to support soup kitchens and community feeding activities.

Both registered and unregistered community organisations may apply to register on the platform. All organisations, regardless of registration status before applying, must complete the platform verification and approval process before performing donation operations.

Examples: soup kitchens, community kitchens, non-profit organisations, community feeding programmes.

Key capabilities:
- Register and manage a Service Consumer organisation profile
- Discover available nearby food donations
- Filter donations according to requirements
- Request available food quantities
- Track request and collection status
- Confirm received donations
- Report problems or discrepancies
- Manage users associated with their organisation

### Individual Organisation Users

Individuals access Last Plate through their own user accounts and act on behalf of an associated organisation. An individual user account does not independently constitute a Service Provider or Service Consumer organisation.

Examples: supermarket donation coordinators, restaurant staff managing surplus, community kitchen representatives.

Key capabilities:
- Register and authenticate individually
- Associate their account with an organisation
- Access functionality according to their assigned permissions
- Perform activities on behalf of their organisation

The process for creating, inviting, joining and approving organisation members will be defined in the Organisation Management specification (Spec 02). Kiro must not invent or implement an unapproved membership workflow.

### Platform Administrators

Responsible for the operation, safety and administration of Last Plate.

Key capabilities:
- Review and approve organisation registrations
- Manage user and organisation accounts
- Monitor food listings and donations
- Investigate reports and disputes
- Suspend or reactivate accounts
- Access operational and impact reports
- Review administrative audit history

## Organisation Platform Roles

Every organisation must register under **exactly one** platform role.

**Service Provider**
- Makes surplus food available to other organisations
- Can: publish listings, approve requests, confirm handovers
- Cannot: request donations

**Service Consumer**
- Receives food donations for community feeding
- Can: discover food, request donations, confirm handovers
- Cannot: publish listings

An organisation profile cannot operate under both roles.

Organisation category and platform role are separate concepts. For example, a supermarket is an organisation category; Service Provider is its platform role.

## Organisation Membership

- Individual users must be associated with an organisation to perform organisation-specific donation operations.
- Multiple individual users may be associated with the same organisation.
- An organisation's platform role determines which business operations its associated users may perform.
- A user's assigned permissions further determine which specific operations they may carry out within their organisation.
- Membership and permission management details will be defined in Spec 02.

## Core User Journeys

### Service Provider Journey

1. Individual user registers and verifies email
2. Establishes organisation association as a Service Provider
3. Organisation submits verification information
4. Administrator approves organisation
5. Authorised user creates food listing
6. Reviews incoming donation requests
7. Approves suitable request (quantity reserved)
8. Coordinates collection or delivery
9. Confirms handover
10. Views impact reporting

### Service Consumer Journey

1. Individual user registers and verifies email
2. Establishes organisation association as a Service Consumer
3. Organisation submits verification information
4. Administrator approves organisation
5. Discovers nearby available food
6. Submits donation request
7. Coordinates collection or delivery (agrees fee if applicable)
8. Receives food
9. Confirms handover
10. Views impact reporting

## MVP Scope

**In scope:**
- User authentication (AWS Cognito)
- Organisation registration, verification and administrator approval
- Individual user accounts and organisation membership
- Food listing management (Service Providers only)
- Nearby food discovery (Service Consumers only)
- Donation requests and Service Provider approval
- Quantity reservation with concurrency protection
- Collection and delivery coordination
- Delivery fee agreement (payment occurs outside the platform)
- Handover confirmation by both parties
- Trust and safety administration
- Basic impact recording and reporting (P0)
- Enhanced dashboards and advanced reporting (P1)
- Email notifications

**Out of scope:**
- Integrated payment processing
- In-platform messaging
- Driver or volunteer marketplace
- AI/LLM features
- Native mobile applications
- Multi-location organisation accounts
- Independent individual food-provider accounts
- Automated identity verification integrations

## Impact Reporting Priority

**P0 – Essential MVP:**
- Record total food listed, requested, approved and actually handed over
- Record number of completed donations
- Record participating organisations by role
- Provide basic reporting sufficient to demonstrate completed food handovers and quantities

**P1 – Enhanced (if time permits):**
- Administrator dashboard enhancements
- Advanced statistics and category breakdowns
- Time-based reporting
- Dashboard summaries for operational activity

P1 reporting must not delay the core donation workflow.

Meal-equivalent estimates must only be introduced when supported by a documented conversion methodology. The system must not invent meal counts from donated quantities.

## Success Measures

**Primary measure:** Total quantity of food successfully handed over (not food advertised)

Supporting metrics:
- Number of approved organisations by role
- Number of food listings created
- Number of donation requests
- Number of completed handovers
- Percentage of approved requests successfully completed
- Time from listing publication to successful handover

## Business Rules Summary

- Only approved Service Provider organisations may publish food donations
- Only approved Service Consumer organisations may request donations
- One platform role per organisation profile
- Service Provider must approve every donation request
- Approval reserves quantity, protected against concurrent over-allocation
- Both parties confirm handover
- Exact addresses disclosed only after request approval
- Delivery fees require explicit agreement; payment occurs outside the platform
- Quantity discrepancies must be reportable and investigable
- Administrative decisions and important workflow changes must be auditable

## Product Authority

The Product Requirements Document (`PRD_LastPlate.md` v1.1) is the definitive source for product requirements. This steering file summarises key product direction for Kiro's reference.

Changes to product decisions require explicit PRD review and Product Owner approval.
