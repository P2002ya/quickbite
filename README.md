# QuickBite — Full Stack Food Delivery Web Application

Development status: [PROGRESS.md](docs/PROGRESS.md).

QuickBite is a Java full-stack food delivery portfolio project developed incrementally against a seven-day capstone target. It uses React, Java 21, Spring Boot and MySQL in a layered monolithic architecture.


## Features and development status

### Implemented

- Ten-table MySQL schema, ten JPA entities and ten Spring Data JPA repositories.
- REST DTOs, validation, standard API responses and centralized exception handling.
- Three-role (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`) registration (`/register`, `/register-owner`), login/logout, session restoration, active-session suspension revocation (`ActiveUserSessionFilter`), BCrypt and session-backed CSRF.
- React protected routes, responsive navigation, restaurant owner onboarding/dashboard (`/owner`), and admin governance (`/admin/restaurants`, `/admin/users`).
- Public restaurant list, search and details pages (excluding pending/rejected/suspended restaurants), with illustrative local restaurant images and delivery fee display.
- Latest Foundation Correction verification: **130/130 backend tests** against isolated `quickbite_test_db` and successful Vite production build (**137 modules**).
- Customer home dashboard remains a placeholder until menu/cart/order phases (Phases 7–11).
### Planned

Phase 7 category/food-item APIs and menu UI; later customer cart, profile/delivery-address, checkout/order workflows, full ADMIN features, end-to-end tests, security hardening and production deployment.
## Tech stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, Vite 6, JavaScript ES6+, Bootstrap 5, React Router 7, Axios |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Jakarta Bean Validation |
| Database | MySQL 8.0 (verified with 8.0.46), MySQL Connector/J |
| Build and tools | Maven Wrapper (Maven 3.10.2), Node.js, npm, Git, MySQL Workbench |
| Testing | Spring Boot Test, MockMvc, repository integration tests, manual browser checks |

## Architecture

```text
React UI / AuthContext / React Router
                |
      Axios (HTTP / JSON / CSRF)
                |
       Spring Security filter chain
                |
       REST Controller / DTOs
                |
        Service / Transactions
                |
     Repository / JPA / Hibernate
                |
           MySQL Database
```

The backend is authoritative for authorization, pricing, totals and business rules. Future modules extend the existing layers rather than introduce a new architecture.

## Repository structure

```text
QuickBite/
├── backend/       # Spring Boot application, schema and tests
├── frontend/      # React/Vite application
├── docs/          # Architecture, requirements and development records
├── AGENTS.md      # Development continuity rules
├── README.md
└── .gitignore
```

## Local setup and running

### Prerequisites

Install Java 21, Node.js and npm, MySQL 8.0 and Git. Maven is supplied through the project wrapper. The verified local environment uses Node.js 24.20.0 and npm 11.19.0. Keep ports 8080 and 5173 available.

### 1. Database setup

Start the MySQL service (MySQL80 on the verified Windows installation). In MySQL Workbench or the MySQL CLI, execute:

```sql
CREATE DATABASE IF NOT EXISTS quickbite_db;
```

Configure credentials using either of the following options. Never commit real credentials.

**Option A — Local profile (recommended for local development)**

Create or edit `backend/src/main/resources/application-local.properties`. This file is intended to be excluded by `.gitignore`. The local profile is active by default through `SPRING_PROFILES_ACTIVE:local`.

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/quickbite_db?serverTimezone=UTC
spring.datasource.username=<your-mysql-username>
spring.datasource.password=<your-mysql-password>
```

Replace the placeholders locally. Do not share this file.

**Option B — Environment variables (PowerShell)**

```powershell
$env:SPRING_PROFILES_ACTIVE = "default"
$env:DB_URL = "jdbc:mysql://localhost:3306/quickbite_db?serverTimezone=UTC"
$env:DB_USERNAME = "<your-mysql-username>"
$env:DB_PASSWORD = "<your-mysql-password>"
```

Set these in the terminal used to start the backend. Avoid recording real secrets in shared scripts or shell transcripts. Production configuration is not yet established.

### 2. Schema initialization

The approved schema uses [schema.sql](backend/src/main/resources/db/schema.sql) for fresh installs and [V2__fc04_ten_table_upgrade.sql](backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql) for upgrading existing 8-table instances, paired with Hibernate `ddl-auto=validate`.

The ten tables are `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, `restaurant_service_areas` and `order_status_history`.

Alternatively, execute the schema script manually against `quickbite_db` and set `$env:SQL_INIT_MODE = "never"` in the backend terminal. Do not use destructive schema generation. The initialization script is not a general schema migration mechanism.

### 3. Start the backend

From the repository root, in PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend: `http://localhost:8080`.

### 4. Start the frontend

In a separate terminal, from the repository root:

```powershell
cd frontend
npm ci
npm run dev -- --strictPort
```

Frontend: `http://localhost:5173`. Use `localhost` consistently; the backend local CORS configuration allows this exact frontend origin. Stop either server with Ctrl+C.

### 5. Try authentication

Open the frontend, register a customer account with dummy development data, then log in. Refresh the customer page to check session restoration and use Logout to end the authenticated session. Public registration never creates administrators. There is no default administrator password; production administrator provisioning remains pending.

## Authentication API

Base URL: `http://localhost:8080/api/auth`.

| Method | Path | Access | Success |
|---|---|---|---|
| GET | /csrf | Public | 200 |
| POST | /register | Public + CSRF | 201 |
| POST | /login | Public + CSRF | 200 |
| GET | /me | Authenticated | 200 |
| POST | /logout | Authenticated + CSRF | 200 |

The API uses `ApiResponse<T>` with `success`, `message`, `status` and `data`. User responses exclude passwords and hashes. Axios sends credentials; CSRF tokens are held in memory and refreshed after authentication changes. The browser manages the session cookie. Frontend route guards are not a substitute for backend authorization.

See [AUTHENTICATION.md](docs/AUTHENTICATION.md) for the complete contract and security lifecycle.

## Testing and verification

Backend regression tests (from `backend/`):

```powershell
.\mvnw.cmd clean test
```

Tests run against the dedicated isolated `quickbite_test_db` database (`test` Spring profile configured in `application-test.properties` + Git-ignored `application-test-local.properties`). Do not point test configuration at development or production data.

Frontend production build (from `frontend/`):

```powershell
npm run build
```

Latest recorded verification on 2026-12-17 (Foundation Correction FC-01–FC-13):

| Check | Result |
|---|---|
| Backend automated tests | 130 passed; 0 failures, errors or skipped (`quickbite_test_db`) |
| JPA entities & repositories | 10 initialized and validated |
| Frontend production build | Successful, 137 modules, 18.18 seconds |
| Live HTTP/API smoke test | Customer/owner registration, onboarding, approval, rejection, suspension, and session revocation verified on ports 8080 & 5173 |
| Database | Ten tables in `quickbite_db` and `quickbite_test_db`; existing 5 users & 4 legacy restaurants preserved |

Manual browser checks also covered responsive layouts, keyboard navigation, validation, CSRF recovery and network errors. These checks are not an automated frontend suite or a formal accessibility audit. Test count is not code coverage. A production build is not a deployment.

## Development roadmap

| Phase | Milestone | Status |
|---|---|---|
| 1 | Project Initialization | Completed |
| 2 | Database Schema & Domain Modeling | Completed |
| 3 | Backend Foundation & Repositories | Completed |
| 4 | Authentication & Spring Security | Completed |
| 5 | React Authentication UI | Completed |
| 6 | Restaurant Management | Completed — `ccaf64b` |
| 7 | Categories, Food Items & Search | Pending |
| 8 | Shopping Cart | Pending |
| 9 | Customer Profile & Delivery Address | Pending |
| 10 | Checkout & Order Processing | Pending |
| 11 | Order History & Status Management | Pending |
| 12 | Admin Dashboard & Management | Pending |
| 13 | Full Stack Integration & UI Improvements | Pending |
| 14 | Testing, Validation & Security Review | Pending |
| 15 | Documentation, GitHub & Final Delivery | Pending |

The seven-day schedule is a target, not a guarantee. No additional paid development tools or services have been purchased.

## Known limitations

Category/menu, cart, checkout, order and complete ADMIN workflows remain pending. Automated frontend testing, dedicated test database, production TLS/cookies, rate limiting, session revocation, admin provisioning, ownership checks and formal accessibility testing remain open review items. Phase 6 is on GitHub as `ccaf64b`; this is not a production release. Do not commit passwords or real customer data.

## Project documentation

- [AGENTS.md](AGENTS.md) — Development rules and architecture guardrails.
- [MASTER-PROMPT.md](docs/MASTER-PROMPT.md) — Master requirements and scope.
- [ARCHITECTURE.md](docs/ARCHITECTURE.md) — Layered architecture.
- [Technical documentation](docs/technical/00-START-HERE.md) — Source-based diagrams and reuse reference.
- [DATABASE-DESIGN.md](docs/DATABASE-DESIGN.md) — Eight-table schema, constraints and ER diagram.
- [AUTHENTICATION.md](docs/AUTHENTICATION.md) — Backend security and frontend authentication.
- [DEVELOPMENT-ROADMAP.md](docs/DEVELOPMENT-ROADMAP.md) — Approved 15-phase roadmap.
- [PROGRESS.md](docs/PROGRESS.md) — Current checkpoint and verification history.
- [DECISION-LOG.md](docs/DECISION-LOG.md) — Technical decisions and issue resolutions.

Before continuing development, read these documents and preserve the approved stack, schema and phase boundaries.
