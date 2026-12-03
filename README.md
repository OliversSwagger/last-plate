# Last Plate

Last Plate is a food rescue platform connecting organisations with surplus edible food to soup kitchens and community feeding organisations.

Built for the **Kiroween 2026 Hackathon** – Y2iH (Year To Improve Humanity) initiative.

> **Project status: not yet release-ready.** Implementation and automated tests are progressing, but real-world checks, cost decisions and several open items remain. See `.kiro/specs/04-food-discovery/release-status.md` for the food discovery and address search work, and `.kiro/HANDOFF.md` for the wider project.

---

## Prerequisites

| Tool | Version |
|---|---|
| Java | 21 |
| Maven | 3.6.3+ |
| Node.js | LTS (20+) |
| npm | 10+ |
| PostgreSQL | 15+ with the **PostGIS** extension (required: the app stores listing locations and searches by distance) |

> **Note:** The Maven installation on this machine defaults `JAVA_HOME` to JDK 8.
> All Maven commands must be prefixed with:
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
> ```
> Consider setting `JAVA_HOME` permanently in your system environment variables.

---

## Local Database Setup

Run the following as a PostgreSQL superuser. The application and the tests both connect as the user **`lastplate_user`**:

```sql
CREATE DATABASE lastplate_dev;
CREATE DATABASE lastplate_test;
CREATE USER lastplate_user WITH PASSWORD 'choose_a_strong_password';
GRANT ALL PRIVILEGES ON DATABASE lastplate_dev TO lastplate_user;
GRANT ALL PRIVILEGES ON DATABASE lastplate_test TO lastplate_user;
```

Then connect to each database and enable PostGIS:

```sql
\c lastplate_dev
GRANT USAGE ON SCHEMA public TO lastplate_user;
GRANT CREATE ON SCHEMA public TO lastplate_user;
CREATE EXTENSION IF NOT EXISTS postgis;

\c lastplate_test
GRANT USAGE ON SCHEMA public TO lastplate_user;
GRANT CREATE ON SCHEMA public TO lastplate_user;
CREATE EXTENSION IF NOT EXISTS postgis;
```

PostGIS must exist **before** the backend first starts: migration `V008__listing_location.sql` (food discovery) adds a `geography(Point,4326)` column and a GiST index, and fails immediately if PostGIS is missing. On Amazon RDS, create the extension once as a user with `rds_superuser`. Check it with `SELECT PostGIS_Version();`. Take a `pg_dump` backup before the first start that applies a new migration to a database you care about.

---

## Backend Setup

Development and tests use **different databases, different variables and separate commands**. Do them in **separate terminal windows**, so settings made for one can never leak into the other.

### Run the backend (development, `lastplate_dev`)

```powershell
cd backend

$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
$env:DB_PASSWORD = "<password of lastplate_user>"     # required: there is no default
$env:SPRING_PROFILES_ACTIVE = "local"

mvn spring-boot:run
```

`DB_URL` and `DB_USERNAME` are optional. They default to `jdbc:postgresql://localhost:5432/lastplate_dev` and `lastplate_user`; set them only if your database differs. The backend does not start without `DB_PASSWORD`.

Under the `local` profile the backend binds to **127.0.0.1 only**, on port 8080.

Health check: **http://127.0.0.1:8080/api/v1/health**

### Local development authentication (no Cognito)

Under the `local` profile the normal Cognito `SecurityConfiguration` is **inactive**. `LocalSecurityConfiguration` is the only security chain, and it adds `LocalDevUserFilter`. That filter reads the `X-Dev-User-Email` request header, finds the user with that email (or creates one with subject `local-dev|<email>`) and acts as that user. Requests without a valid header get `401 DEV_USER_REQUIRED`, except the health endpoint and CORS preflight.

Frontend setup, in `frontend`:

1. Create `frontend/.env.local` (gitignored) containing `VITE_DEV_USER_EMAIL=you@example.com`.
2. Run `npm run dev`. The app shows you as signed in as that email, and every API call sends the header.
3. To switch persona, change the value in `.env.local` and restart `npm run dev`.
4. To make a user an administrator, run in `lastplate_dev`: `UPDATE users SET is_admin = true WHERE email = 'you@example.com';`

Emails are lower-cased before lookup. An existing user whose stored email contains upper-case letters will not match; a second user is created instead.

Security restrictions:

- Anyone who can reach the backend can impersonate any user. That is why the backend refuses to start under `local` unless `server.address` is `127.0.0.1`, `localhost` or `::1`, and logs a warning at startup.
- Never use the `local` profile in a deployment, and never expose the port.
- The frontend bypass works only in the Vite dev server (`import.meta.env.DEV`) and only when `VITE_DEV_USER_EMAIL` is set. A production build (`npm run build`) removes it and sends no such header.
- Production authentication (Cognito JWT, `SecurityConfiguration`, `UserResolutionFilter`) is unchanged.

### Run the backend tests (`lastplate_test`)

Open a **new** terminal. Tests connect to `jdbc:postgresql://localhost:5432/lastplate_test` as `lastplate_user`. That URL and user are fixed in `backend/src/test/resources/application-test.yml`; `DB_URL` and `DB_USERNAME` are ignored by tests.

```powershell
cd backend

$env:JAVA_HOME = "C:\Program Files\Java\jdk-21"

# Make sure nothing from a development shell is set in this window
Remove-Item Env:DB_URL, Env:DB_USERNAME, Env:DB_PASSWORD, Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
Remove-Item Env:SPRING_DATASOURCE_URL, Env:SPRING_DATASOURCE_USERNAME, Env:SPRING_DATASOURCE_PASSWORD -ErrorAction SilentlyContinue
Remove-Item Env:GEOCODING_PROVIDER, Env:GEOCODING_API_KEY, Env:GEOCODING_AWS_REGION -ErrorAction SilentlyContinue

$env:TEST_DB_PASSWORD = "<password of lastplate_user on lastplate_test>"   # required: there is no default

mvn test
```

If a test run says it is not connected to `lastplate_test` or that more than the `test` profile is active, a variable from another shell is still set. Close the window and start again. The bulk-data performance test also refuses to run unless the server reports the database name `lastplate_test`.

> **One-time step after pulling this change:** the test profile moved from `src/main/resources` to `src/test/resources`. Run `mvn clean test` once, so the old `target/classes/application-test.yml` (which Maven does not remove by itself) is deleted. Otherwise a stale copy could end up in a packaged JAR.

### Backend environment variables

| Variable | Default | Meaning |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/lastplate_dev` | JDBC URL for the application (not used by tests) |
| `DB_USERNAME` | `lastplate_user` | Database user for the application (not used by tests) |
| `DB_PASSWORD` | **none (required)** | Database password for the application. Never commit it |
| `TEST_DB_PASSWORD` | **none (required for tests)** | Password of `lastplate_user` on `lastplate_test`. Used only by `mvn test` |
| `COGNITO_ISSUER_URI` | project user pool | JWT issuer for token validation |
| `COGNITO_USERINFO_URI` | project user pool | Cognito UserInfo endpoint (reads the email on first sign-in) |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:5173` | Allowed frontend origin. No wildcard in production |
| `GEOCODING_PROVIDER` | `disabled` | `disabled` or `amazon-location` (address search for listing locations and search origins) |
| `GEOCODING_AWS_REGION` | `eu-west-1` | Amazon Location Service region |
| `GEOCODING_API_KEY` | empty | Optional Amazon Location API key, local development only. Set it in the shell environment, never in a file. See `docs/DISCOVERY_AND_GEOCODING_SETUP.md` section 3.1.1 |

AWS credentials are never set through configuration: the backend uses the default AWS credential chain (the instance role in production), unless the optional `GEOCODING_API_KEY` is set for local development.

### Food discovery and address search

- Providers confirm a listing's collection location with **Find address** on the listing form. Consumers search for food near their location or a typed address, nearest first, within a radius (default 25 km, maximum 100 km).
- Address search is **off by default** (`GEOCODING_PROVIDER=disabled`), so the app builds, starts and is tested without AWS. When it is off, listings can still be saved as drafts, but they cannot be published until a location is confirmed.
- To use real address search you need an AWS identity allowed to call `geo-places:Geocode` on `arn:aws:geo-places:eu-west-1::provider/default`, and `GEOCODING_PROVIDER=amazon-location`. **Each provider lookup is a billable AWS request at the "Stored" rate, which has not yet been verified for this project.**
- Exact addresses and coordinates are never returned by any API. Search results show the city and a distance rounded to the nearest kilometre.
- **Run the backend as a single instance.** The per-user limit on address searches (20 per minute) is held in memory, so it resets on restart and is not shared between instances.
- Setup details, the IAM policy, limitations and the residual location-privacy risk are in [`docs/DISCOVERY_AND_GEOCODING_SETUP.md`](docs/DISCOVERY_AND_GEOCODING_SETUP.md).

### Data source notice (Amazon Location)

Address search uses Amazon Location Service. AWS requires that users are told about its data sources: see [Data sources and attribution](https://docs.aws.amazon.com/location/latest/developerguide/data-attribution.html). The application shows this notice beside every address search and in the footer of every page.

---

## Frontend Setup

```powershell
cd frontend

# Install dependencies
npm install

# Start the development server
npm run dev

# Run tests
npm test

# Type-check and build for production
npm run build
```

The frontend starts on **http://localhost:5173**

The Vite dev server proxies `/api/*` requests to the backend at `localhost:8080` — no CORS configuration is needed during local development.

### Environment variables

Copy `.env.example` to `.env.local` for local overrides:

```powershell
Copy-Item frontend\.env.example frontend\.env.local
```

`VITE_API_BASE_URL` can remain empty to use the Vite proxy during development.

---

## Project Structure

```
last-plate/
├── .kiro/            # Kiro configuration (steering, specs, hooks)
├── backend/          # Spring Boot application (Java 21, Maven)
├── docs/             # Project documentation
├── frontend/         # React application (TypeScript, Vite)
├── .gitignore
├── LICENSE
└── README.md
```

See `.kiro/steering/structure.md` for the complete directory structure definition.

---

## Documentation

| Document | Description |
|---|---|
| `docs/PRD_LastPlate.md` | Product Requirements |
| `docs/SAD_LastPlate.md` | Software Architecture |
| `docs/TIP_LastPlate.md` | Technical Implementation Plan |
| `docs/Kiro-Specification_LastPlate.md` | Kiro Implementation Guidance |
| `docs/DISCOVERY_AND_GEOCODING_SETUP.md` | Food discovery and address search: setup, IAM, limits, privacy, tests |
| `.kiro/specs/04-food-discovery/release-status.md` | What is verified and what is still open for food discovery |

---

## Licence

MIT – see [LICENSE](LICENSE)
