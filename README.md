# QuickBite — Full Stack Food Delivery Web Application

Development status: [PROGRESS.md](docs/PROGRESS.md).

QuickBite is a multi-role Java full-stack food delivery marketplace (`Smart Meals. Smarter Ordering.`) developed incrementally using React 19, Java 21, Spring Boot 4.2.0, Spring Security, Spring Data JPA, Hibernate, and MySQL 8.

## Features and development status

### Implemented (Phases 1–10 Complete)

- **Three-Role Marketplace & Security:** `CUSTOMER`, `RESTAURANT_OWNER`, and `ADMIN` registration (`/register`, `/register-owner`), server-side HTTP session authentication, active-session & credential-change revocation (`ActiveUserSessionFilter`), BCrypt password hashing (strength 10), session-backed CSRF (`X-CSRF-TOKEN`), and role/ownership isolation.
- **Secure Email Password Recovery (`Phase 9E`):** Enumeration-safe self-service reset (`/forgot-password`, `/reset-password?token=...`) for `CUSTOMER` and `RESTAURANT_OWNER` accounts using `32`-byte CSPRNG tokens stored hashed (`SHA-256`, `15`-min expiry, single use), bounded IP/account rate limiting, env-configured SMTP (`quickbite.mail.enabled`, `MAIL_HOST`/`MAIL_USERNAME`/`MAIL_PASSWORD`), and automatic invalidation of prior sessions via `password_updated_at`.
- **Restaurant Onboarding & Serviceability:** Owner onboarding (`PENDING` -> `ADMIN` approval/rejection/suspension), PIN-code delivery serviceability (`restaurant_service_areas`), delivery fees, and open/closed kitchen management (`/owner`, `/admin/restaurants`, `/admin/users`).
- **Global Delivery Location, Profile & Saved Addresses (`Phase 9B–9D`):** Persistent navbar delivery PIN selector (`LocationContext`, `LocationSelectorModal`), customer profile & `HOME`/`WORK`/`OTHER` saved address CRUD (`/profile`, `/api/profile/addresses`) with user-locked default selection & legacy missing-PIN safeguards, PIN-filtered discovery, and server-side Cart Guardian PIN/address enforcement (preserving existing carts and offering `/api/cart/location-alternatives`).
- **Categories, Menus & Smart Meal Finder:** Global category management (`/admin/categories`), owner menu CRUD & availability toggles, public restaurant menus (`/restaurants/:id`), and food/budget/dietary/PIN-code discovery (`/meals`) with dish-specific open-license imagery and neutral SVG fallback.
- **Persistent Shopping Cart & Intelligent Cart Guardian:** Customer-scoped carts with `1..20` quantity validation, one-restaurant-per-cart conflict confirmation, changed-price and unavailable-item detection, same-restaurant replacement suggestions (`/api/cart/suggestions`, `/api/cart/items/{id}/replace`), floating cart clearance, and guest `+ Add -> Login <-> Register` intent preservation.
- **Database Foundation (`V4` 16 Tables):** `users` (`password_updated_at`), `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, `restaurant_service_areas`, `order_status_history`, `favorites`, `reviews`, `coupons`, `coupon_redemptions`, `customer_addresses`, and `password_reset_tokens`.

### Planned (Phases 11–15; 11C Local Verified)

- **Phase 10:** Transactional checkout (address/instruction/coupon snapshots, COD & labelled simulated UPI) completed at `4f72393`.
- **Phase 11A–11C:** Lifecycle foundation, Smart Kitchen Command Center, and restaurant operations (`accept/reject/start/ready`, persisted capacity/busy mode) are local and verified; 11C awaits acceptance.
- **Phases 11D–12:** Real-time order lifecycle (`READY`, delivery confirmation, verified reviews, smart reorder, support workflow), and admin governance & audit trail.
- **Phases 13–15:** Premium UX & Pune-first marketplace expansion (`13A–13B`), provider-independent AI Meal Copilot & deterministic `BigDecimal` meal optimization (`13C–13E`), DB-backed analytics & favorites (`13F–13G`), testing/CI (`14`), and final interview/demo delivery (`15`).
## Tech stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, Vite 6, JavaScript ES6+, Bootstrap 5, Lucide React, React Router 7, Axios |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security, Spring Data JPA, Hibernate, Jakarta Bean Validation |
| Database | MySQL 8.0 (verified with 8.0.46), MySQL Connector/J |
| Build and tools | Maven Wrapper, Node.js, npm, Git, MySQL Workbench |
| Testing | Spring Boot Test, JUnit 5, Mockito, MockMvc, repository integration tests (`quickbite_test_db`) |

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

The approved schema uses [schema.sql](backend/src/main/resources/db/schema.sql) for fresh installs and non-destructive upgrade scripts (`V2__fc04_ten_table_upgrade.sql`, `V3__fourteen_table_and_ready_status.sql`, and upcoming Phase 9A `V4__phase9_addresses_and_password_reset.sql`) paired with Hibernate `ddl-auto=validate`.

See [DATABASE-DESIGN.md](docs/DATABASE-DESIGN.md) for the complete table definitions, constraints, and ER diagram.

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

Latest recorded Phase 9 verification (`9E` complete) on `quickbite_test_db`: **156/156** backend tests passed and Vite built **2,368** modules (automated Chrome DOM checks remain blocked by missing `DevToolsActivePort` and are tracked in [PROGRESS.md](docs/PROGRESS.md)). See [PROGRESS.md](docs/PROGRESS.md) for live test counts after each phase.

## Development roadmap

| Phase | Milestone | Status |
|---|---|---|
| 1–7 | Initialization through Categories, Food Items & Search | Completed |
| 8 / 8R | Shopping Cart, Intelligent Cart Guardian & Recovery | Completed |
| 9 | Location Intelligence, Cart Serviceability, Profile, Addresses & Password Reset (`9A–9E`) | Completed |
| 10–12 | Checkout/Payment Simulation, Kitchen Ops/Live Orders & Admin Control | Phase 10 completed; 11A–11C local verified; 11D–12 pending |
| 13–15 | UX, AI Meal Copilot, Optimization, Analytics, Testing/CI & Delivery | Pending |

Detailed phase & subphase breakdown (`13A–13G`): [DEVELOPMENT-ROADMAP.md](docs/DEVELOPMENT-ROADMAP.md). No paid services or external commercial APIs are used.

## Known limitations

Profile saved addresses UI, Forgot Password recovery, cart-level PIN serviceability enforcement, kitchen order lifecycle, admin analytics, AI Meal Copilot, automated frontend tests (`frontend/package.json`), and headless browser DOM automation remain pending across Phases 9–14. Phase 10 transactional checkout is completed at `4f72393`. Never commit passwords, reset tokens, or real customer data.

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
