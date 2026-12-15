# QuickBite — Full Stack Food Delivery Web Application

QuickBite is a Java full-stack food delivery portfolio project developed incrementally against a seven-day capstone target. It uses React, Java 21, Spring Boot and MySQL in a layered monolithic architecture.

> **Current status (2026-12-16):** Phases 1–4 completed. Phase 5 (React Authentication UI) implementation and local integration testing completed; documentation and local Git checkpoint pending. Next: Phase 6 — Restaurant Management, after approval. The application is not yet a complete food delivery system or production deployment.

## Features and development status

### Implemented

- Eight-table relational database and eight JPA entities and repositories, with 29 custom derived repository methods.
- Standard REST response envelope, feature-specific DTOs, Bean Validation and centralized exception handling.
- Customer registration, login, logout and session restoration using Spring Security and BCrypt.
- Session-backed CSRF protection, restricted local CORS and CUSTOMER/ADMIN authorization.
- React registration and login forms, reusable UI components, responsive navigation, protected routes and error recovery.
- Customer and administrator placeholder dashboards for authentication verification.

### Planned

Restaurant management and browsing, categories and food menus, search, shopping cart, customer profile, delivery address, transactional checkout, order history and status management, full admin dashboard, final integration and security review.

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

The approved schema uses [schema.sql](backend/src/main/resources/db/schema.sql), non-destructive `CREATE TABLE IF NOT EXISTS` initialization and Hibernate `ddl-auto=validate`. With the default SQL initialization enabled, startup creates missing tables before entity validation.

The eight tables are `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders` and `order_items`.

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

Tests use the configured local MySQL database; a dedicated test database is pending. Do not point the test configuration at production data.

Frontend production build (from `frontend/`):

```powershell
npm run build
```

Latest recorded verification on 2026-12-16:

| Check | Result |
|---|---|
| Backend automated tests | 83 passed; 0 failures, errors or skipped |
| Backend startup | Successful, 15.453 seconds |
| JPA repositories | 8 initialized |
| Frontend production build | Successful, 122 modules, 6.33 seconds |
| Browser authentication | Customer/admin login, refresh, logout and route restrictions manually confirmed |
| Database | Eight tables; existing constraints preserved |

Manual browser checks also covered responsive layouts, keyboard navigation, validation, CSRF recovery and network errors. These checks are not an automated frontend suite or a formal accessibility audit. Test count is not code coverage. A production build is not a deployment.

## Development roadmap

| Phase | Milestone | Status |
|---|---|---|
| 1 | Project Initialization | Completed |
| 2 | Database Schema & Domain Modeling | Completed |
| 3 | Backend Foundation & Repositories | Completed |
| 4 | Authentication & Spring Security | Completed |
| 5 | React Authentication UI | Technical work complete; checkpoint pending |
| 6 | Restaurant Management | Next after approval |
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

Business modules and complete dashboards remain unfinished. Production HTTPS and cookie policy, rate limiting, session revocation, administrator provisioning, resource ownership checks, dedicated test database, automated frontend tests and formal accessibility review remain pending. The local Git checkpoint and GitHub publication are not yet verified. Do not include credentials, real customer data, session IDs or live CSRF tokens in the repository.

## Project documentation

- [AGENTS.md](AGENTS.md) — Development rules and architecture guardrails.
- [MASTER-PROMPT.md](docs/MASTER-PROMPT.md) — Master requirements and scope.
- [ARCHITECTURE.md](docs/ARCHITECTURE.md) — Layered architecture.
- [DATABASE-DESIGN.md](docs/DATABASE-DESIGN.md) — Eight-table schema, constraints and ER diagram.
- [AUTHENTICATION.md](docs/AUTHENTICATION.md) — Backend security and frontend authentication.
- [DEVELOPMENT-ROADMAP.md](docs/DEVELOPMENT-ROADMAP.md) — Approved 15-phase roadmap.
- [PROGRESS.md](docs/PROGRESS.md) — Current checkpoint and verification history.
- [DECISION-LOG.md](docs/DECISION-LOG.md) — Technical decisions and issue resolutions.

Before continuing development, read these documents and preserve the approved stack, schema and phase boundaries.
