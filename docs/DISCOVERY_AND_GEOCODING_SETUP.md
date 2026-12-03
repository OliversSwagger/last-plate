# Food Discovery and Address Search – Setup Notes

Setup and operating notes for Specification 04 (Food Discovery). The approved requirements, design and test plan are in `.kiro/specs/04-food-discovery/`. Current verification and open release items are in `.kiro/specs/04-food-discovery/release-status.md`.

This file describes how things work and how to configure them. It does not claim that the feature is ready for release.

---

## 1. What the feature does

- **Providers** type a collection address on the listing form, press **Find address**, and pick a candidate. The confirmed position is saved with the listing. Nothing is saved from an unconfirmed lookup, and saving a listing never contacts the address service.
- **Consumers** search for food near their location or near a typed address, within a radius (default 25 km, maximum 100 km), nearest first. Searching never contacts the address service.
- A listing needs a confirmed location before it can be published. Listings created before this feature keep no location until their provider edits them and confirms one. They stay visible in a browse without a location, and are left out of distance searches.

## 2. Prerequisites

| Requirement | Detail |
|---|---|
| PostgreSQL with PostGIS | The `V008__listing_location.sql` migration adds a `geography(Point,4326)` column and a GiST index. PostGIS must already be installed in each database: `CREATE EXTENSION postgis;` as a privileged user (on Amazon RDS, as a user with `rds_superuser`). The migration fails immediately if it is missing. |
| Databases | `lastplate_dev` and `lastplate_test`, both with PostGIS. |
| Backup | Take a `pg_dump` of a database before the first start that applies V008. |

Check PostGIS in each database:

```sql
SELECT PostGIS_Version();
```

## 3. Backend configuration

Settings live in `backend/src/main/resources/application.yml`. No secrets are involved in these settings.

| Environment variable | Default | Meaning |
|---|---|---|
| `GEOCODING_PROVIDER` | `disabled` | `disabled`: no AWS calls, "Find address" reports that address search is unavailable. `amazon-location`: use Amazon Location Service Places. Any other value stops the application from starting. |
| `GEOCODING_AWS_REGION` | `eu-west-1` | Region of the Amazon Location Service endpoint. |
| `GEOCODING_API_KEY` | empty | Optional Amazon Location API key, for local development only (see 3.1.1). Environment variable only; never written to a file. |

Other settings (change in `application.yml`):

| Property | Default | Meaning |
|---|---|---|
| `discovery.default-radius-km` | 25 | Radius used when a search gives a location but no radius. |
| `discovery.max-radius-km` | 100 | Largest radius a search may ask for. |
| `discovery.max-page-size` | 50 | Largest page size. |
| `geocoding.low-confidence-threshold` | 0.80 | Matches scoring below this, or that are not a specific address, are flagged with a warning. |
| `geocoding.rate-limit.requests-per-minute` | 20 | Address searches allowed per user per minute. |

The other backend variables (`DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `COGNITO_ISSUER_URI`, `COGNITO_USERINFO_URI`, `CORS_ALLOWED_ORIGINS`) are described in the main README.

### 3.1 Credentials

The backend uses the default AWS credential provider chain. In production this is the instance role of the backend service. Locally it is your AWS profile or environment. **Never put AWS keys in configuration files, source code or logs.**

#### 3.1.1 Local development with an Amazon Location API key (optional)

For local development only, address search can be authorised by an Amazon Location **API key** instead of AWS credentials. Leave `GEOCODING_API_KEY` unset in any deployed environment, so the instance role is used.

When `GEOCODING_API_KEY` is set (and `GEOCODING_PROVIDER=amazon-location`), the backend sends the key with each Geocode request and does not sign the request with AWS credentials. When it is not set, nothing changes: the default AWS credential chain is used. A blank value counts as not set. All other request settings are unchanged (South Africa only, at most five candidates, English, `Storage` use for a listing's location, `SingleUse` for search origins), and so are the confidence flag, the per-user rate limit and the privacy rules.

**What the key must allow (check in the Amazon Location console or with the CLI):**

- Status **Active**, and not expired.
- Allowed **actions** include `geo-places:Geocode` (or `geo-places:*`). A key made only for the older place-index actions (`geo:SearchPlaceIndexForText`) will not work, because the backend calls the v2 Places API.
- Allowed **resources** include `arn:aws:geo-places:eu-west-1::provider/default`, in the same region as the key.
- No **client restrictions**. The backend is a server and sends no `Referer` header or app identifier, so a referer or app restriction would block it.

To inspect the key's settings without printing its value, run (from any shell with AWS CLI access):

```
aws location describe-key --key-name <KeyName> --region eu-west-1 --query "{Status:Status,Expires:ExpireTime,Restrictions:Restrictions}"
```

Do not remove the `--query`: without it the output includes the key value.

**Supplying the key safely.** The key is a secret: anyone who has it can make allowed requests at your cost. It must only ever be in the environment of the shell (or IDE run configuration) that starts the backend. Never put it in `application.yml`, `application-local.yml`, any `frontend/.env*` file (frontend variables are readable by every visitor), source code, tests or documentation, and never commit it.

To avoid saving the key in your shell history, read it with a hidden prompt (Windows PowerShell):

```
$s = Read-Host "Geocoding API key" -AsSecureString
$env:GEOCODING_API_KEY = [System.Net.NetworkCredential]::new("", $s).Password
$env:GEOCODING_PROVIDER = "amazon-location"
```

Then start the backend from the same window (`mvn spring-boot:run` with the `local` profile, as in the README). To stop using the key, close that window or remove the variable: `Remove-Item Env:GEOCODING_API_KEY`.

**How the backend keeps it out of logs and errors:** the key is excluded from the settings object's `toString`, the backend logs only the error type and HTTP status of a failed call, it does not chain the SDK exception when a key is in use, and the key is never included in any message returned to the browser. Keep `software.amazon.awssdk` loggers off `DEBUG` (the request URL contains the key at that level).

**Rotate and expire.** Use a separate key for local development. If a key is ever pasted into a chat, ticket or committed file, delete it in the Amazon Location console and create a new one.

**Run the tests in a different window.** `GEOCODING_PROVIDER` and `GEOCODING_API_KEY` in the environment override the test profile's `geocoding.provider: disabled`, so a window set up for real address search must not be used for `mvn test`. Tests must never call AWS. Use the separate test window described in the README, which clears these variables.

### 3.2 IAM permission (least privilege)

The backend role needs one action on one resource:

```json
{
  "Version": "2012-10-17",
  "Statement": [
    {
      "Effect": "Allow",
      "Action": "geo-places:Geocode",
      "Resource": "arn:aws:geo-places:eu-west-1::provider/default"
    }
  ]
}
```

No other Amazon Location actions are used.

### 3.3 Trying real address search locally

Address search is off by default. To try it, you need an AWS identity with the permission above, then:

```powershell
$env:GEOCODING_PROVIDER = "amazon-location"
# AWS credentials come from your normal AWS profile or environment variables
```

**Cost warning.** Every "Find address" click by a provider is a billable request. Provider lookups are made with `IntendedUse=Storage` because the position is saved, which AWS bills at its highest "Stored" rate. That rate has not been verified for this project (see the release status file), and no free allowance should be assumed to cover it. Consumer lookups use `SingleUse`.

## 4. Address search limits and known limitations

- **Rate limit is in memory.** It counts per user inside one backend process. A restart resets it, several backend instances would each count separately, and it does not stop one person using several accounts. **Run the backend as a single instance** (for App Runner, set the maximum instance count to 1) until a shared limiter is approved.
- **Accuracy is unverified** for informal and rural South African addresses until the real-world smoke test has been done. The user always sees candidates and confirms one; low-confidence matches carry a warning.
- **Straight-line distance.** Distances are geodesic, not travel time.
- **Provider outage.** If address search is unavailable the form still saves a draft, and the location can be confirmed later by editing the listing.
- **The exact address is never shown back to its owner**, so editing a listing means typing the address again. If the address is changed and not confirmed, the saved location is removed.

## 5. Privacy

- Coordinates are as private as the exact address. No API returns them. Discovery results show the city and a distance rounded to the nearest whole kilometre (0 means under 1 km).
- Residual risk: an approved consumer who repeats searches from many different locations could narrow down where a listing is. Whole-kilometre rounding, consumer-only access and organisation approval reduce this. There is no per-consumer limit on discovery searches and no detection of this pattern. The Product Owner has asked that this risk stays documented (`requirements.md` section 8).
- The address search and discovery code is written not to log addresses, labels or coordinates. No log-capture test confirms this yet (test P-03 has not been written), so it is not verified.

## 6. Attribution notice (required)

AWS requires that users are told where Amazon Location data comes from, with a link to https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html. The application shows this notice:

- under the address field on the listing form
- under the search-near-an-address field on the browse page
- in the footer of every page

This README and this file carry it as well. The Product Owner still has to confirm that this meets the AWS requirement (release items R-1 and R-2), including Section 82 of the AWS Service Terms.

## 7. Tests

Backend tests that use the database run against `lastplate_test` (PostGIS required). The test URL and user are fixed in `backend/src/test/resources/application-test.yml`, and the password comes from `TEST_DB_PASSWORD` (no default). Use a separate terminal with no development variables set. From the `backend` directory:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
Remove-Item Env:DB_URL, Env:DB_USERNAME, Env:DB_PASSWORD, Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
$env:TEST_DB_PASSWORD = "<password of lastplate_user on lastplate_test>"
mvn -B test
```

The plan and performance test `DiscoveryQueryPlanTest`:

- refuses to run unless `SELECT current_database()` returns exactly `lastplate_test` (the datasource URL is deliberately not used), and is then reported as skipped
- creates about 10,000 listings tagged `perf-<uuid>`, and removes only those rows in a `finally` block, even when a check fails
- writes the query plans to `backend/target/discovery-query-plans.txt` (send this file to the Product Owner so the plans can be recorded in `performance-evidence.md`)

Frontend (from the `frontend` directory): `npm test` and `npm run build`.

## 8. Related files

| File | Purpose |
|---|---|
| `.kiro/specs/04-food-discovery/requirements.md` | Requirements, decisions D1–D13, acceptance checklist |
| `.kiro/specs/04-food-discovery/design.md` | Design, research findings, IAM, cost model |
| `.kiro/specs/04-food-discovery/test-plan.md` | Test plan and manual smoke tests S-01 to S-09 |
| `.kiro/specs/04-food-discovery/tasks.md` | Tasks, progress, release items R-1 to R-10 |
| `.kiro/specs/04-food-discovery/release-status.md` | What is verified and what is still open |
