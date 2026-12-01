# Last Plate – Hand-off Note

Written 1 December 2026. This is a snapshot for anyone (or any new session) picking the project up. The approved documents in `docs/` and the steering files in `.kiro/steering/` remain the authority; this note only records where the work stands.

## Working rules in force
- No Git commit, push or deployment without Product Owner approval. **Nothing has been committed yet.**
- No new dependencies or architecture changes without approval.
- The shell tool in the Kiro environment fails with `spawn EPERM`. The Product Owner runs builds and tests and reports results. Never claim a build or test passed unless a result was shown.
- Java commands need `JAVA_HOME = C:\Program Files\Java\jdk-21`.

## Status by specification
| Spec | Scope | State |
|---|---|---|
| 00 Foundation | Backend and frontend skeleton, health endpoint | Done and run |
| 01+02 Auth and organisations | Cognito sign-in, user resolution, organisation registration, verification, admin decisions, audit log | Written; sign-in path not yet exercised end to end |
| 03 Food listings | Create, publish, withdraw, browse by category | Written |
| 04 Discovery | Only the category filter exists. **No coordinates or PostGIS distance search yet** | Partial |
| 05 Donation requests | Request, approve (pessimistic lock plus reservation), reject, cancel, address shown only when approved | Written |
| 06 Handover | Fee acceptance, provider and consumer confirmation, automatic discrepancy flag | Written |
| 07 Admin and reporting | Incident reports, admin review, discrepancy list, audit events, impact totals | Written (P0 plus basic totals) |
| 08 Notifications and release | Outbox after commit, retry dispatcher, logging sender | Code written. SES adapter blocked (see decisions). Release tasks are manual |

## Test results last reported
- Backend: **58 passed, 0 failures** (includes the UserInfo client, the user-resolution filter and the filter-order integration test). Frontend: 10 passed.
- Not covered by any automated test: the real Cognito sign-in and UserInfo call, and the full donation journey against a live database. That is what the end-to-end check below is for.

## Decisions made
- API authentication uses the Cognito **access token**. The ID token is not used.
- Cognito access tokens carry no email. On a user's first sign-in the backend reads the email from the Cognito UserInfo endpoint and stores it. Failures are explicit: 403 `EMAIL_REQUIRED`, 503 `USER_INFO_UNAVAILABLE`, 409 `ACCOUNT_CONFLICT`. Known users never trigger a network call. `users.email` stays `NOT NULL`.
- `UserResolutionFilter` is deliberately not a Spring bean and is registered after `BearerTokenAuthenticationFilter`.
- PostgreSQL native enums use `@JdbcTypeCode(SqlTypes.NAMED_ENUM)`. Do not use nullable enum parameters in queries.
- The Product Owner keeps `@Profile("!local")` on `SecurityConfiguration` for local convenience. **With the `local` profile there is no security chain and no resolved user**, so organisation, listing, request and handover calls fail. Remove it before any deployment.

## Open decisions for the Product Owner
1. Approve the AWS SDK dependency (`software.amazon.awssdk:sesv2`) for the Amazon SES adapter.
2. Backend hosting (App Runner recommended) and frontend hosting (Amplify recommended).
3. Whether to build the PostGIS distance search (Spec 04) before release.

## How to run locally
- Backend, with security on (do not use the `local` profile). Set only the password; the URL and username default to `lastplate_dev` on localhost as `lastplate_user`, and `DB_URL` / `DB_USERNAME` override them:
  `$env:DB_PASSWORD = "<your password>"`, then `mvn spring-boot:run`.
  In an IDE, set `DB_PASSWORD` as an environment variable in the run configuration and make sure no `local` profile is active.
- Frontend: `npm install`, `npm run dev` (port 5173).
- Cognito app client must allow scopes `openid`, `email`, `phone`, the callback `http://localhost:5173/auth/callback`, the sign-out URL `http://localhost:5173`, and read access to the `email` attribute. Sign out and in again after changing scopes.
- First administrator: after that user has signed in once, run
  `UPDATE users SET is_admin = true WHERE email = '<their email>';`

## Next step: end-to-end check (14 steps)
1. Provider registers and submits verification. 2. Consumer does the same. 3. Admin approves both and checks the audit log. 4. Provider creates and publishes a listing. 5. Consumer requests part of it; a duplicate request is refused. 6. No address is visible while Pending. 7. Provider approves; reserved and remaining quantities update. 8. Consumer sees the address. 9. Both confirm the handover; request becomes Completed. 10. Repeat with mismatched quantities; admin sees the discrepancy. 11. Consumer files a report; admin resolves it; note and audit events appear. 12. Impact page shows totals per unit. 13. `SELECT event_type, status, attempts FROM notifications` shows rows; logs say "Email NOT delivered". 14. Anonymous API call returns 401; a non-admin gets a permission error on admin pages.

## Known gaps and risks
- No concurrency test yet for quantity reservation (the security rules require one; it needs a real database).
- Design and task documents are missing for Specs 03, 05, 06 and 07, and the design for Spec 08. Requirements exist for each.
- Not built: listing photos and document upload (S3), manual discrepancy reporting, registration and verification emails, a view of failed notifications, auditing of permission-denied events, listing edit screen, role-aware navigation.
- Navigation shows all links to every signed-in user; the backend enforces the real permissions.
- Only the Spec 00 foundation and part of Spec 02 have been seen working; everything else is verified only by unit tests.
