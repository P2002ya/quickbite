# 06 — Testing, Local Setup and Maintainability

## Reproducible development setup

| Component | Approved local setup | Actual source anchor |
|---|---|---|
| Java backend | Java 21, Spring Boot 4.2.0, Maven Wrapper | `backend/pom.xml`, `backend/mvnw.cmd` |
| Database | MySQL 8.0, `quickbite_db` | `backend/src/main/resources/db/schema.sql` |
| Frontend | React/Vite, JavaScript, Bootstrap, React Router, Axios | `frontend/package.json`, `frontend/src` |
| Frontend dev server | `http://localhost:5173` | Vite development configuration |
| Backend API | `http://localhost:8080/api` | `application.properties`, `axiosClient.js` |

### Run on Windows PowerShell (from project root)

```powershell
# Terminal A — backend (set DB_* environment variables privately first)
cd .\backend
.\mvnw.cmd spring-boot:run

# Terminal B — frontend
cd ..
npm --prefix .\frontend run dev
```

Do not copy real DB credentials into documentation or Git-tracked scripts. `application.properties` uses environment-variable placeholders for datasource values. Database must be reachable before running integration tests.

### Build and regression commands

```powershell
# From QuickBite project root
npm --prefix .\frontend run build

cd .\backend
.\mvnw.cmd clean test
```

**Baseline evidence (17 Dec 2026):** `vite build` succeeded with 135 modules; Maven reported **112 tests, zero failures, zero errors, zero skipped, BUILD SUCCESS** (user-provided Phase 6 terminal results). This documentation was generated from source review; the commands were **not rerun** by this package.

## Test inventory in committed source

| Test class | Purpose |
|---|---|
| `QuickbiteApplicationTests` | Application/context startup |
| `controller/AuthControllerIntegrationTests` | Registration, login and auth API integration |
| `controller/SessionIntegrationTests` | Session persistence, expiry/logout behavior |
| `controller/RestaurantControllerIntegrationTests` | Public restaurant API behavior |
| `controller/AdminRestaurantControllerIntegrationTests` | ADMIN restaurant API and authorization/CSRF scenarios |
| `dto/AuthDtoValidationTests` | Authentication DTO validation |
| `dto/DtoValidationTests` | General DTO validation |
| `exception/GlobalExceptionHandlerTests` | Consistent error envelope |
| `repository/RepositoryIntegrationTests` | JPA repository querying and entity/schema behavior |
| `security/PasswordEncoderTests` | BCrypt password encoder behavior |
| `security/RoleAuthorizationTests` | CUSTOMER/ADMIN route protection |
| `security/SecurityProtectionTests` | Security/CSRF protections |
| `service/AuthenticationIntegrationTests` | Authentication service behavior |
| `service/RegistrationIntegrationTests` | Registration service behavior |
| `service/RestaurantServiceIntegrationTests` | Restaurant service validation, CRUD/status and search logic |

The 15 test source files above match the Phase 6 terminal report. Counts for individual classes should be drawn from the latest Surefire output, not assumed to be unchanged forever.

## Maintenance verification matrix

| Change to implement | Required verification |
|---|---|
| New restaurant field | Update SQL/JPA/DTO/service/form/response docs; verify POST/PUT and existing rows |
| New public restaurant filter | Update repository JPQL, service, API adapter and search UI; test blank/case-insensitive filters |
| New role or authorization rule | Verify API 401/403 and frontend guard; do not rely on UI only |
| New state-changing API | Verify CSRF success and failure, duplicate submission handling |
| New entity relationship | Update `schema.sql`, JPA association and ER diagram, use test database |
| New feature module (Category/Food/Cart/Orders) | Add Controller→Service→Repository, DTO validation, tests, **new sequence diagrams** |
| New image strategy | Verify list/detail image consistency and licensing/attribution |

## Manual acceptance checklist for implemented flows

- Register valid CUSTOMER; reject bad fields/duplicate email.
- Sign in, restore existing session after browser refresh, and sign out.
- Verify direct guest ADMIN API request yields 401, CUSTOMER request yields 403; ADMIN allowed.
- Verify CSRF protection on POST/PUT/PATCH (no token must fail).
- Public list/search excludes closed restaurants; inspect name, city and cuisine behavior.
- Public details shows correct restaurant; invalid/nonexistent ID surfaces error UI.
- ADMIN can list all restaurants including closed, create restaurant, edit restaurant, close/reopen restaurant.
- Refresh pages to confirm changes are persisted in MySQL rather than only in React state.
- Verify images and nav on desktop and 390px mobile viewport; ensure buttons and overflow remain usable.

## Architecture/process gaps identified from source

1. **Not production readiness:** no evidence of production HTTPS, secure cookies across deployed origins, login throttling, centralized monitoring or dedicated test DB.
2. **Data safety:** documented repository tests connect to the configured local MySQL instance. Never run these against production; prefer isolated test fixtures and a dedicated test database.
3. **Frontend test automation:** no committed frontend test suite was identified; Vite build checks compilation/bundling, not user behavior.
4. **Feature boundaries:** database entities/repositories for Food, Category, Cart, Orders do not equal implemented controller/service endpoints. UI/menu and checkout are not available yet.
5. **Restaurant visibility:** detail lookup returns by ID without verifying restaurant open status. Decide requirements before exposing public deployment.
6. **Images:** list and details image mappings differ; choose a unified strategy later, and document licensing of illustrative assets.
7. **Security auditing:** simple pattern scans do not prove absence of all credentials; review staged diffs, history and configuration before publishing.

## Support procedure for a broken local app

```mermaid
flowchart TD
    A[Page or API failing] --> B{Vite reachable on 5173?}
    B -->|No| C[Start frontend: npm run dev]
    B -->|Yes| D{Backend reachable on 8080?}
    D -->|No| E[Check Spring Boot logs and MySQL connectivity]
    D -->|Yes| F{HTTP status?}
    F -->|401| G[Check authentication and session cookie]
    F -->|403| H[Check ADMIN authority and CSRF token]
    F -->|400| I[Inspect DTO validation and request payload]
    F -->|404| J[Check route, ID and controller mappings]
    F -->|500| K[Read server logs, service and DB errors]
    C --> L[Retry after corrective action]
    E --> L
    G --> L
    H --> L
    I --> L
    J --> L
    K --> L
```

Note: `npm run build` does **not** start the Vite server; use `npm run dev` in a terminal kept open for the browser. Do not routinely kill unknown processes or reset databases as a first troubleshooting step.

## Source-controlled documentation workflow

1. Inspect existing source before changing a design or API contract.
2. Implement one feature with tests, run builds, verify UI.
3. Update only related architecture, endpoint, sequence, database and test sections; keep current status factual.
4. Review `git diff` and staged files for credentials; keep local DB configuration ignored.
5. Commit locally with a meaningful message; push only with the user's explicit approval.

**Source anchors:** committed `backend/src/test/java/**`, `backend/pom.xml`, `frontend/package.json`, source configuration and supplied Phase 6 test/build logs. Existing project decision logs and roadmap remain authoritative for future work.
