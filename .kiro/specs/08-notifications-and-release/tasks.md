# Specification 08 – Tasks

Status legend: [x] done in code, [ ] open

## Code
- [x] V007 notification outbox migration
- [x] `NotificationRequestedEvent`, `NotificationService` (after-commit, new transaction, failures swallowed)
- [x] `NotificationDispatcher` with retry and permanent failure
- [x] `EmailSender` port and `LoggingEmailSender`
- [x] Events published from organisation decisions, donation requests and handovers
- [x] Unit tests for the dispatcher
- [ ] Amazon SES adapter. **Blocked on Product Owner approval of the dependency** `software.amazon.awssdk:sesv2` (a new library; Amazon SES itself is already approved)
- [ ] Registration and verification-submitted emails
- [ ] Administrator view of FAILED notifications

## Decisions needed from the Product Owner
| Decision | Recommendation |
|---|---|
| Approve `software.amazon.awssdk:sesv2` for the SES adapter | Yes, with the SDK BOM pinned in `pom.xml` |
| Backend hosting (App Runner vs Elastic Beanstalk) | App Runner, as already recommended |
| Frontend hosting (Amplify vs S3 + CloudFront) | Amplify Hosting |
| Whether `@Profile("!local")` on `SecurityConfiguration` stays | Remove before any deployment |

## Manual release tasks (cannot be done from the repository)
- [ ] Verify the sending domain or address in Amazon SES; request production access if the account is in the sandbox
- [ ] Create the production RDS PostgreSQL instance and enable the PostGIS extension
- [ ] Store database credentials in AWS Secrets Manager; set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `COGNITO_ISSUER_URI`, `CORS_ALLOWED_ORIGINS` on the backend service
- [ ] Add the production callback and sign-out URLs to the Cognito app client; set `VITE_COGNITO_CLIENT_ID` and `VITE_COGNITO_REDIRECT_URI` for the frontend build
- [ ] Deploy backend and frontend; confirm HTTPS only
- [ ] Create the first administrator: set `is_admin = true` on that user's row in `users`
- [ ] Create demonstration accounts and sample data through the real application flows
- [ ] CloudWatch log group and alarm for application errors
- [ ] Confirm AWS cost controls and service quotas before provisioning
