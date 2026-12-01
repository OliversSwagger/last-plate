# Last Plate

Last Plate is a food rescue platform connecting organisations with surplus edible food to soup kitchens and community feeding organisations.

Built for the **Kiroween 2026 Hackathon** – Y2iH (Year To Improve Humanity) initiative.

---

## Prerequisites

| Tool | Version |
|---|---|
| Java | 21 |
| Maven | 3.6.3+ |
| Node.js | LTS (20+) |
| npm | 10+ |
| PostgreSQL | 15+ with PostGIS extension |

> **Note:** The Maven installation on this machine defaults `JAVA_HOME` to JDK 8.
> All Maven commands must be prefixed with:
> ```powershell
> $env:JAVA_HOME = "C:\Program Files\Java\jdk-21"
> ```
> Consider setting `JAVA_HOME` permanently in your system environment variables.

---

## Local Database Setup

Run the following as a PostgreSQL superuser:

```sql
CREATE DATABASE lastplate_dev;
CREATE DATABASE lastplate_test;
CREATE USER lastplate WITH PASSWORD 'your_password';
GRANT ALL PRIVILEGES ON DATABASE lastplate_dev TO lastplate;
GRANT ALL PRIVILEGES ON DATABASE lastplate_test TO lastplate;
```

Then connect to each database and enable PostGIS:

```sql
\c lastplate_dev
GRANT USAGE ON SCHEMA public TO lastplate;
GRANT CREATE ON SCHEMA public TO lastplate;
CREATE EXTENSION IF NOT EXISTS postgis;

\c lastplate_test
GRANT USAGE ON SCHEMA public TO lastplate;
GRANT CREATE ON SCHEMA public TO lastplate;
CREATE EXTENSION IF NOT EXISTS postgis;
```

---

## Backend Setup

```powershell
cd backend

# Set required environment variables
$env:JAVA_HOME    = "C:\Program Files\Java\jdk-21"
$env:DB_URL       = "jdbc:postgresql://localhost:5432/lastplate_dev"
$env:DB_USERNAME  = "lastplate_user"
$env:DB_PASSWORD  = "your_password"
$env:SPRING_PROFILES_ACTIVE = "local"

# Run the backend
mvn spring-boot:run

# Run tests
mvn test
```

The backend starts on **http://localhost:8080**

Health check: **http://localhost:8080/api/v1/health**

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

---

## Licence

MIT – see [LICENSE](LICENSE)
