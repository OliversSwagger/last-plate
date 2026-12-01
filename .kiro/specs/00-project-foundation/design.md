# Specification 00 – Project Foundation
## design.md

**Status:** Approved  
**Priority:** P0  
**Dependencies:** requirements.md approved

---

## 1. Design Overview

This design defines the complete technical approach for creating the Last Plate project skeleton. It follows the approved SAD and applies the requirements defined in `requirements.md`.

The design covers:
- Backend Maven project structure and Spring Boot configuration
- Frontend Vite + React project structure and configuration
- Database configuration and initial Flyway migration
- API conventions and global exception handling
- CORS configuration
- Frontend library evaluation and recommendation

**No business logic or authentication is implemented in this specification.**

---

## 2. Backend Design

### 2.1 Maven Project Structure

```
backend/
├── src/
│   ├── main/
│   │   ├── java/za/co/y2ih/lastplate/
│   │   │   ├── LastPlateApplication.java
│   │   │   ├── modules/
│   │   │   │   └── health/
│   │   │   │       └── HealthController.java
│   │   │   └── infrastructure/
│   │   │       ├── web/
│   │   │       │   ├── GlobalExceptionHandler.java
│   │   │       │   └── dto/
│   │   │       │       ├── ErrorResponse.java
│   │   │       │       └── HealthResponse.java
│   │   │       └── configuration/
│   │   │           └── CorsConfiguration.java
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-local.yml
│   │       ├── application-test.yml
│   │       └── db/migration/
│   │           └── V001__initial_schema.sql
│   └── test/
│       └── java/za/co/y2ih/lastplate/
│           ├── LastPlateApplicationTest.java
│           └── modules/health/
│               └── HealthControllerTest.java
├── pom.xml
└── .mvn/
    └── wrapper/
```

**Module structure foundation:**
The module directories (`identity/`, `organisation/`, `foodlisting/`, etc.) will be created as empty packages during this specification to establish the structure. No implementation belongs in those modules yet.

### 2.2 Maven Dependencies (pom.xml)

```xml
<parent>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-parent</artifactId>
    <version>4.2.0</version>
    <relativePath/>
</parent>

<properties>
    <java.version>21</java.version>
    <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
</properties>

<dependencies>
    <!-- Spring Boot Web (REST API) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>

    <!-- Spring Boot Data JPA -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-data-jpa</artifactId>
    </dependency>

    <!-- Spring Boot Validation -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-validation</artifactId>
    </dependency>

    <!-- PostgreSQL Driver -->
    <dependency>
        <groupId>org.postgresql</groupId>
        <artifactId>postgresql</artifactId>
        <scope>runtime</scope>
    </dependency>

    <!-- Hibernate Spatial (PostGIS support) -->
    <dependency>
        <groupId>org.hibernate.orm</groupId>
        <artifactId>hibernate-spatial</artifactId>
    </dependency>

    <!-- Flyway Starter (Boot 4 requires the starter, not flyway-core alone) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-flyway</artifactId>
    </dependency>

    <!-- Flyway PostgreSQL Dialect Support (required in Boot 4) -->
    <dependency>
        <groupId>org.flywaydb</groupId>
        <artifactId>flyway-database-postgresql</artifactId>
    </dependency>

    <!-- Spring Boot Test (includes JUnit 5, Mockito, Spring Boot Test support) -->
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

**Rationale:**
- `spring-boot-starter-web`: REST API support with embedded Tomcat
- `spring-boot-starter-data-jpa`: JPA/Hibernate persistence
- `spring-boot-starter-validation`: Bean Validation (JSR-380) support
- `postgresql`: PostgreSQL JDBC driver
- `hibernate-spatial`: PostGIS geographical type support (bundled with Hibernate 7.4 in Boot 4.2)
- `spring-boot-starter-flyway` + `flyway-database-postgresql`: Required for Flyway auto-configuration in Boot 4.x
- `spring-boot-starter-test`: JUnit 5, Mockito, `@MockitoBean`, Spring Boot test utilities

**Spring Security is intentionally excluded from Spec 00.** It will be added in Spec 01 when authentication is implemented.

### 2.3 Application Configuration (application.yml)

**application.yml** (base configuration):
```yaml
spring:
  application:
    name: last-plate
  jpa:
    hibernate:
      ddl-auto: validate
    show-sql: false
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.spatial.dialect.PostgisPG95Dialect
  flyway:
    enabled: true
    locations: classpath:db/migration
    baseline-on-migrate: true

server:
  port: 8080
  servlet:
    context-path: /

api:
  base-path: /api/v1
```

**application-local.yml** (local development overrides):
```yaml
spring:
  datasource:
    url: ${DB_URL:jdbc:postgresql://localhost:5432/lastplate_dev}
    username: ${DB_USERNAME:lastplate}
    password: ${DB_PASSWORD:changeme}
  jpa:
    show-sql: true
  flyway:
    clean-disabled: false

logging:
  level:
    za.co.y2ih.lastplate: DEBUG
    org.springframework.web: DEBUG
```

**application-test.yml** (test configuration):
```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/lastplate_test
    username: ${DB_USERNAME:lastplate}
    password: ${DB_PASSWORD:changeme}
  jpa:
    show-sql: false
  flyway:
    clean-disabled: false

logging:
  level:
    za.co.y2ih.lastplate: INFO
```

**Configuration notes:**
- `ddl-auto=validate`: Hibernate validates schema matches entities but never creates or alters tables (Flyway owns schema)
- `PostgisPG95Dialect`: Hibernate Spatial dialect for PostGIS support
- `baseline-on-migrate=true`: Allows Flyway to work with an existing database that has no Flyway history yet
- Credentials externalized via environment variables with local defaults

### 2.4 Initial Flyway Migration

**db/migration/V001__initial_schema.sql:**
```sql
-- Last Plate - Initial Schema
-- Establishes database schema versioning

-- Flyway automatically creates its own schema_history table.
-- This migration creates a minimal confirmation record.

CREATE TABLE IF NOT EXISTS platform_info (
    id SERIAL PRIMARY KEY,
    platform_name VARCHAR(100) NOT NULL,
    version VARCHAR(50) NOT NULL,
    initialized_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO platform_info (platform_name, version)
VALUES ('Last Plate', '1.0.0-SNAPSHOT');

-- Confirm PostGIS extension is available
-- (Must be enabled manually: CREATE EXTENSION IF NOT EXISTS postgis;)
-- This query will fail if PostGIS is not installed, alerting early.
SELECT PostGIS_Version();
```

**Migration strategy:**
- V001 establishes baseline and confirms PostGIS availability
- Future entity tables will be added in subsequent specifications
- Migrations are immutable once applied; new changes require new versioned files

### 2.5 Health Endpoint Implementation

**HealthController.java:**
```java
package za.co.y2ih.lastplate.modules.health;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import za.co.y2ih.lastplate.infrastructure.web.dto.HealthResponse;

import java.time.Instant;

@RestController
@RequestMapping("${api.base-path}/health")
public class HealthController {

    @GetMapping
    public HealthResponse checkHealth() {
        return new HealthResponse(
            "UP",
            "Last Plate API",
            "1.0.0-SNAPSHOT",
            Instant.now()
        );
    }
}
```

**HealthResponse.java:**
```java
package za.co.y2ih.lastplate.infrastructure.web.dto;

import java.time.Instant;

public record HealthResponse(
    String status,
    String application,
    String version,
    Instant timestamp
) {}
```

**Example response:**
```json
{
  "status": "UP",
  "application": "Last Plate API",
  "version": "1.0.0-SNAPSHOT",
  "timestamp": "2026-11-26T12:00:00Z"
}
```

### 2.6 Global Exception Handler

**GlobalExceptionHandler.java:**
```java
package za.co.y2ih.lastplate.infrastructure.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import za.co.y2ih.lastplate.infrastructure.web.dto.ErrorResponse;

import java.time.Instant;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            WebRequest request) {
        
        ErrorResponse error = new ErrorResponse(
            "INTERNAL_ERROR",
            "An unexpected error occurred",
            Instant.now(),
            request.getDescription(false)
        );

        return ResponseEntity
            .status(HttpStatus.INTERNAL_SERVER_ERROR)
            .body(error);
    }
}
```

**ErrorResponse.java:**
```java
package za.co.y2ih.lastplate.infrastructure.web.dto;

import java.time.Instant;

public record ErrorResponse(
    String errorCode,
    String message,
    Instant timestamp,
    String path
) {}
```

**Example error response:**
```json
{
  "errorCode": "INTERNAL_ERROR",
  "message": "An unexpected error occurred",
  "timestamp": "2026-11-26T12:00:00Z",
  "path": "uri=/api/v1/some-endpoint"
}
```

### 2.7 CORS Configuration

**CorsConfiguration.java:**
```java
package za.co.y2ih.lastplate.infrastructure.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
public class WebCorsConfiguration {

    @Value("${cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of(allowedOrigins.split(",")));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
```

**Configuration approach:**
- Default local origin: `http://localhost:5173` (Vite default)
- Production origin configured via `cors.allowed-origins` environment variable
- Credentials allowed (required for future authentication cookies/headers)

### 2.8 Testing Strategy

**LastPlateApplicationTest.java:**
```java
package za.co.y2ih.lastplate;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class LastPlateApplicationTest {

    @Test
    void contextLoads() {
        // Confirms Spring application context loads successfully
    }
}
```

**HealthControllerTest.java:**
```java
package za.co.y2ih.lastplate.modules.health;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HealthController.class)
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void shouldReturnHealthStatus() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.application").value("Last Plate API"));
    }
}
```

---

## 3. Frontend Design

### 3.1 Frontend Project Structure

```
frontend/
├── public/
├── src/
│   ├── app/
│   │   ├── App.tsx
│   │   ├── router.tsx
│   │   └── providers.tsx
│   ├── components/
│   │   ├── layout/
│   │   │   ├── AppLayout.tsx
│   │   │   └── Navigation.tsx
│   │   ├── common/
│   │   │   └── LoadingSpinner.tsx
│   │   └── ui/
│   │       └── (shadcn components added via CLI)
│   ├── features/
│   │   └── health/
│   │       └── HealthCheck.tsx
│   ├── services/
│   │   └── api/
│   │       ├── client.ts
│   │       └── healthService.ts
│   ├── types/
│   │   └── api.ts
│   ├── lib/
│   │   └── utils.ts
│   ├── styles/
│   │   └── index.css
│   └── main.tsx
├── .env.example
├── package.json
├── tsconfig.json
├── tsconfig.app.json
├── tsconfig.node.json
├── vite.config.ts
├── tailwind.config.js (if Tailwind v3)
└── components.json (shadcn/ui config)
```

**Feature directory placeholders:**
The following feature directories will be created as empty directories: `authentication/`, `organisations/`, `donations/`, `discovery/`, `requests/`, `handovers/`, `administration/`, `reporting/`. They will receive implementation in subsequent specifications.

### 3.2 Package Dependencies (package.json core)

```json
{
  "name": "last-plate-frontend",
  "private": true,
  "version": "1.0.0",
  "type": "module",
  "scripts": {
    "dev": "vite",
    "build": "tsc && vite build",
    "preview": "vite preview",
    "lint": "eslint .",
    "test": "vitest"
  },
  "dependencies": {
    "react": "^18.3.1",
    "react-dom": "^18.3.1",
    "react-router-dom": "^7.1.0",
    "@tanstack/react-query": "^5.62.0"
  },
  "devDependencies": {
    "@types/react": "^18.3.0",
    "@types/react-dom": "^18.3.0",
    "@vitejs/plugin-react": "^4.3.0",
    "typescript": "~5.6.0",
    "vite": "^6.0.0",
    "tailwindcss": "^4.0.0",
    "@tailwindcss/vite": "^4.0.0",
    "vitest": "^2.1.0",
    "@testing-library/react": "^16.0.0",
    "@testing-library/jest-dom": "^6.6.0",
    "eslint": "^9.0.0"
  }
}
```

**Additional libraries to be added pending Product Owner approval (see section 4):**
- None yet. Decisions on form libraries, validation, HTTP client wrapper are deferred to design evaluation below.

**shadcn/ui installation:**
shadcn/ui is not installed via npm as a package. It is scaffolded via CLI, which copies individual component source files into `src/components/ui/`. The CLI command is:

```bash
npx shadcn@latest init
```

This will create `components.json` and allow selective component installation.

### 3.3 Vite Configuration (vite.config.ts)

```typescript
import path from "path";
import tailwindcss from "@tailwindcss/vite";
import react from "@vitejs/plugin-react";
import { defineConfig } from "vite";

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: {
      "@": path.resolve(__dirname, "./src"),
    },
  },
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: "http://localhost:8080",
        changeOrigin: true,
      },
    },
  },
});
```

**Vite proxy:**
During local development, `/api/*` requests are proxied to the backend at `localhost:8080`. This avoids CORS issues during development while maintaining separate dev servers.

### 3.4 TypeScript Configuration

**tsconfig.json:**
```json
{
  "files": [],
  "references": [
    { "path": "./tsconfig.app.json" },
    { "path": "./tsconfig.node.json" }
  ],
  "compilerOptions": {
    "baseUrl": ".",
    "paths": {
      "@/*": ["./src/*"]
    }
  }
}
```

**tsconfig.app.json:**
```json
{
  "compilerOptions": {
    "target": "ES2020",
    "useDefineForClassFields": true,
    "lib": ["ES2020", "DOM", "DOM.Iterable"],
    "module": "ESNext",
    "skipLibCheck": true,
    "moduleResolution": "bundler",
    "allowImportingTsExtensions": true,
    "isolatedModules": true,
    "moduleDetection": "force",
    "noEmit": true,
    "jsx": "react-jsx",
    "strict": true,
    "noUnusedLocals": true,
    "noUnusedParameters": true,
    "noFallthroughCasesInSwitch": true,
    "noUncheckedSideEffectImports": true,
    "baseUrl": ".",
    "paths": {
      "@/*": ["./src/*"]
    }
  },
  "include": ["src"]
}
```

### 3.5 Tailwind CSS Configuration

**src/styles/index.css:**
```css
@import "tailwindcss";
```

Tailwind CSS v4 uses a simplified configuration approach. The `@import "tailwindcss"` directive loads all Tailwind utilities. No separate `tailwind.config.js` is required unless custom theme extensions are needed.

If Tailwind v3 is used instead (depending on shadcn compatibility), a standard `tailwind.config.js` will be created.

### 3.6 API Service Layer

**services/api/client.ts:**
```typescript
const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || "/api/v1";

export async function apiRequest<T>(
  endpoint: string,
  options?: RequestInit
): Promise<T> {
  const url = `${API_BASE_URL}${endpoint}`;
  
  const response = await fetch(url, {
    ...options,
    headers: {
      "Content-Type": "application/json",
      ...options?.headers,
    },
  });

  if (!response.ok) {
    const error = await response.json().catch(() => ({}));
    throw new Error(error.message || "Request failed");
  }

  return response.json();
}
```

**services/api/healthService.ts:**
```typescript
import { apiRequest } from "./client";
import type { HealthResponse } from "@/types/api";

export const healthService = {
  check: () => apiRequest<HealthResponse>("/health"),
};
```

**types/api.ts:**
```typescript
export interface HealthResponse {
  status: string;
  application: string;
  version: string;
  timestamp: string;
}
```

### 3.7 Application Shell and Routing

**app/App.tsx:**
```tsx
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { RouterProvider } from "react-router-dom";
import { router } from "./router";

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      refetchOnWindowFocus: false,
    },
  },
});

function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <RouterProvider router={router} />
    </QueryClientProvider>
  );
}

export default App;
```

**app/router.tsx:**
```tsx
import { createBrowserRouter } from "react-router-dom";
import { AppLayout } from "@/components/layout/AppLayout";
import { HealthCheck } from "@/features/health/HealthCheck";

export const router = createBrowserRouter([
  {
    path: "/",
    element: <AppLayout />,
    children: [
      {
        index: true,
        element: <HealthCheck />,
      },
    ],
  },
]);
```

**components/layout/AppLayout.tsx:**
```tsx
import { Outlet } from "react-router-dom";
import { Navigation } from "./Navigation";

export function AppLayout() {
  return (
    <div className="min-h-screen bg-gray-50">
      <Navigation />
      <main className="container mx-auto px-4 py-8">
        <Outlet />
      </main>
    </div>
  );
}
```

**components/layout/Navigation.tsx:**
```tsx
export function Navigation() {
  return (
    <nav className="bg-white shadow-sm">
      <div className="container mx-auto px-4 py-4">
        <h1 className="text-2xl font-bold text-gray-900">Last Plate</h1>
        <p className="text-sm text-gray-600">Food Rescue Platform</p>
      </div>
    </nav>
  );
}
```

**features/health/HealthCheck.tsx:**
```tsx
import { useQuery } from "@tanstack/react-query";
import { healthService } from "@/services/api/healthService";

export function HealthCheck() {
  const { data, isLoading, error } = useQuery({
    queryKey: ["health"],
    queryFn: healthService.check,
  });

  if (isLoading) {
    return <div>Loading...</div>;
  }

  if (error) {
    return <div>Error: {error.message}</div>;
  }

  return (
    <div className="rounded-lg border bg-white p-6 shadow-sm">
      <h2 className="text-lg font-semibold">Backend Health Check</h2>
      <dl className="mt-4 space-y-2">
        <div>
          <dt className="font-medium text-gray-700">Status:</dt>
          <dd className="text-gray-900">{data?.status}</dd>
        </div>
        <div>
          <dt className="font-medium text-gray-700">Application:</dt>
          <dd className="text-gray-900">{data?.application}</dd>
        </div>
        <div>
          <dt className="font-medium text-gray-700">Version:</dt>
          <dd className="text-gray-900">{data?.version}</dd>
        </div>
      </dl>
    </div>
  );
}
```

### 3.8 Environment Configuration

**.env.example:**
```
# Backend API base URL
# Leave blank to use Vite proxy during local development
VITE_API_BASE_URL=
```

Actual `.env` file (gitignored) can override this during local development or deployment.

---

## 4. Frontend Library Evaluation and Recommendation

The Product Owner requested evaluation of three candidate libraries before approval. Here is the analysis and recommendation.

### 4.1 HTTP Client: Native Fetch vs Axios

**Native `fetch` evaluation:**

| Aspect | Assessment |
|---|---|
| **TanStack Query integration** | Excellent. TanStack Query works seamlessly with any Promise-returning function. No special adapter needed. |
| **Request/response interceptors** | Not built-in. Interceptor pattern must be implemented manually (wrapping `fetch` in a helper function, as shown in `api/client.ts` above). |
| **Error handling** | Manual. `fetch` does not reject on HTTP error status codes (4xx, 5xx); must check `response.ok` explicitly. |
| **Bundle size** | Zero. Native browser API. |
| **Browser support** | Excellent (all modern browsers, included in target ES2020). |
| **Future authentication** | Straightforward. Token injection via custom wrapper or TanStack Query default options. |

**Axios evaluation (if added):**

| Aspect | Assessment |
|---|---|
| **TanStack Query integration** | Excellent. Works with TanStack Query. |
| **Request/response interceptors** | Built-in. `axios.interceptors.request.use()` / `axios.interceptors.response.use()`. |
| **Error handling** | Automatic. Rejects promise on 4xx/5xx by default. |
| **Bundle size** | ~13KB minified + gzipped. |
| **Browser support** | Excellent. |
| **Future authentication** | Straightforward. Token injection via interceptor. |

**Recommendation: Use native `fetch` with a thin wrapper (as designed in `api/client.ts`).**

**Rationale:**
- TanStack Query manages request lifecycle, caching, and retry; the HTTP client's role is minimal.
- Authentication token injection can be handled cleanly in the wrapper function or via TanStack Query's `defaultOptions`.
- Axios adds 13KB for features that are not critical at this stage.
- If interceptor needs grow complex in later specifications, Axios can be introduced with minimal refactoring (the abstraction in `api/client.ts` isolates the implementation).

**Decision required:** Product Owner approval to proceed without Axios for Spec 00.

### 4.2 Form Library: React Hook Form

**React Hook Form evaluation:**

| Aspect | Assessment |
|---|---|
| **Suitability for MVP forms** | Excellent. Handles listing creation, organisation registration, donation requests without complexity. |
| **shadcn/ui integration** | First-class. shadcn/ui form components are designed to work with React Hook Form out of the box. |
| **Bundle size** | ~9KB minified + gzipped (one of the smallest form libraries). |
| **Performance** | Excellent. Uses uncontrolled inputs by default, minimizing re-renders on each keystroke. |
| **TypeScript support** | Excellent. Full type inference for form values. |
| **Validation integration** | Works seamlessly with Zod via `@hookform/resolvers/zod`. |
| **Learning curve** | Low. API is intuitive; widely documented. |

**TanStack Form alternative (not recommended for this project):**
- Stricter TypeScript inference
- Smaller ecosystem
- Less shadcn/ui documentation
- Overkill for this project's form complexity

**Recommendation: Use React Hook Form.**

**Rationale:**
- Industry standard for React forms in 2026
- Best shadcn/ui integration
- Smallest bundle size in its category
- Minimal re-renders improve performance on large forms
- Zod integration is clean and type-safe

**Dependencies to add if approved:**
```json
"react-hook-form": "^7.54.0",
"@hookform/resolvers": "^3.9.0"
```

**Decision required:** Product Owner approval to add React Hook Form in Spec 00 or defer to Spec 02 (when forms are actually needed).

**Design recommendation:** Defer React Hook Form installation to Spec 02 (Organisation Management) when the first actual form is implemented. Spec 00 does not need any forms. This keeps Spec 00's scope minimal.

### 4.3 Validation Library: Zod

**Zod evaluation:**

| Aspect | Assessment |
|---|---|
| **Use alongside React Hook Form** | Excellent. `@hookform/resolvers/zod` provides seamless integration. |
| **Type-safe API response parsing** | Excellent. Zod schemas can validate and parse API responses, ensuring runtime type safety. |
| **Bundle size** | ~14KB minified + gzipped. |
| **TypeScript inference** | Excellent. TypeScript types are automatically inferred from Zod schemas. |
| **Validation rules** | Comprehensive. Covers all common validation needs (required, min/max, email, regex, custom). |
| **Error messages** | Customizable and clear. |

**Recommendation: Use Zod.**

**Rationale:**
- Single source of truth for validation logic (can be reused client-side and server-side if needed)
- Automatic TypeScript type inference from schemas eliminates duplicate type definitions
- API response validation catches backend contract violations early
- 14KB is reasonable for the value provided
- Industry standard for schema validation in TypeScript projects

**Dependencies to add if approved:**
```json
"zod": "^3.24.0"
```

**Design recommendation:** Defer Zod installation to Spec 02 (when forms and validation are needed). Spec 00 health check does not require validation.

---

## 5. Implementation Sequence

This design will be implemented in the following order:

1. **Backend project initialization**
   - Create Maven project structure
   - Configure `pom.xml` with approved dependencies
   - Create YAML configuration files
   - Create initial migration `V001__initial_schema.sql`
   - Create health endpoint and DTOs
   - Create global exception handler
   - Configure CORS
   - Write backend tests

2. **Frontend project initialization**
   - Run `npm create vite@latest` with React + TypeScript template
   - Install approved dependencies (React Router, TanStack Query, Tailwind CSS v4)
   - Configure Vite (path aliases, proxy)
   - Configure TypeScript (`tsconfig.json`, `tsconfig.app.json`)
   - Configure Tailwind CSS
   - Initialize shadcn/ui via CLI (`npx shadcn@latest init`)
   - Create directory structure (feature folders, services, components, etc.)
   - Implement API service layer with native `fetch` wrapper
   - Implement application shell, routing, and layout
   - Implement health check feature component
   - Write frontend tests

3. **Integration verification**
   - Start backend on `localhost:8080`
   - Confirm Flyway migration applies successfully
   - Confirm health endpoint returns HTTP 200
   - Start frontend on `localhost:5173`
   - Confirm frontend successfully calls backend health endpoint
   - Confirm CORS allows communication
   - Run all tests (backend and frontend)

4. **Documentation**
   - Expand `README.md` with local setup instructions
   - Create `CONTRIBUTING.md` with development guidelines
   - Document environment variables

5. **Product Owner review**
   - Present working applications
   - Confirm structure matches requirements
   - Confirm no hardcoded secrets
   - Confirm tests pass

---

## 6. Testing Strategy

### 6.1 Backend Tests

**Context load test** (`LastPlateApplicationTest`):
- Confirms Spring Boot application context loads successfully with all configured beans

**Health endpoint test** (`HealthControllerTest`):
- Confirms `GET /api/v1/health` returns HTTP 200
- Confirms response JSON structure matches `HealthResponse`

### 6.2 Frontend Tests

**Health check component test:**
```typescript
import { render, screen, waitFor } from "@testing-library/react";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { HealthCheck } from "./HealthCheck";
import { healthService } from "@/services/api/healthService";

// Mock the health service
vi.mock("@/services/api/healthService");

test("displays health check data", async () => {
  const mockData = {
    status: "UP",
    application: "Last Plate API",
    version: "1.0.0",
    timestamp: "2026-11-26T12:00:00Z",
  };

  vi.mocked(healthService.check).mockResolvedValue(mockData);

  const queryClient = new QueryClient();
  
  render(
    <QueryClientProvider client={queryClient}>
      <HealthCheck />
    </QueryClientProvider>
  );

  await waitFor(() => {
    expect(screen.getByText("UP")).toBeInTheDocument();
    expect(screen.getByText("Last Plate API")).toBeInTheDocument();
  });
});
```

---

## 7. Summary of Product Owner Decisions Required

Before tasks can be generated, the Product Owner must approve:

| Decision | Recommendation | Defer? |
|---|---|---|---|
| **HTTP client** | Native `fetch` with wrapper (no Axios) | No – needed in Spec 00 |
| **React Hook Form** | Approved, but defer installation to Spec 02 | Yes – defer to Spec 02 |
| **Zod** | Approved, but defer installation to Spec 02 | Yes – defer to Spec 02 |

**Rationale for deferral:**
Spec 00 has no forms or complex validation. Installing React Hook Form and Zod now adds dependencies that won't be used until Spec 02. Cleaner to introduce them when first needed.

**If the Product Owner prefers to install them now for completeness, that is acceptable and will be included in tasks.**

---

*Design prepared by Kiro. Waiting for Product Owner approval before generating `tasks.md`.*
