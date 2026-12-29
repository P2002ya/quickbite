# QuickBite — Architecture Overview

<!-- QB-CURRENT-START -->
**Current architecture checkpoint:** React 19 (`LocationContext`, `CartContext`, `AuthContext`) → Axios → Spring Security (`ActiveUserSessionFilter` + credential-timestamp revocation) → REST Controller → Service → Spring Data JPA Repository → Hibernate (`ddl-auto=validate`) → MySQL 8 (`16` tables via `V4`). **Phase 9 (`9A–9E`)** completed (location discovery, cart serviceability, profile & saved addresses CRUD, and rate-limited password recovery); **Phase 10** (transactional checkout, COD/demo UPI, retry/cancel, coupons, instructions, receipts) is implemented locally and browser verified, awaiting acceptance/commit.
<!-- QB-CURRENT-END -->

**Last updated:** 2026-12-27 (Phase 9 Complete)
**Status:** Phases 1–9 (`9A–9E`) completed; Phases 10–15 pending.
**Next phase:** Phase 11 — Smart Kitchen Operations & Real-Time Order Intelligence. Start only after Phase 10 acceptance and explicit approval.

## 1. High-Level Layered Architecture

QuickBite is a modular layered monolithic REST application. React uses Axios to call Spring MVC controllers, which delegate to services and Spring Data JPA repositories. Authentication, marketplace governance, categories/menus, search, and shopping cart workflows are implemented; saved addresses, location-aware ordering, checkout, kitchen operations, admin control center, AI Meal Copilot, and analytics follow in Phases 9–13.

```text
React frontend (Vite, JavaScript, Bootstrap, React Router)
        | Axios / HTTP / JSON / session cookie / CSRF header
        v
Spring Security filter chain (CORS, CSRF, authentication, authorization)
        |
        v
REST controllers (Spring MVC, DTOs, Bean Validation)
        |
        v
Service layer (business rules, transactions, authorization)
        |
        v
Repository layer (Spring Data JPA)
        |
        v
Hibernate ORM / JDBC / MySQL (quickbite_db)
```

Authentication additionally uses AuthenticationManager → DaoAuthenticationProvider → CustomUserDetailsService → UserRepository, with BCrypt password verification.

## 2. Repository Layout

```text
QuickBite/
├── backend/
│   ├── src/main/java/com/quickbite/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── dto/auth/
│   │   ├── dto/user/
│   │   ├── entity/
│   │   ├── exception/
│   │   ├── repository/
│   │   ├── response/
│   │   ├── security/
│   │   └── service/
│   ├── src/main/resources/
│   │   ├── application.properties
│   │   ├── application-local.properties (local only; Git ignored)
│   │   └── db/schema.sql
│   ├── src/test/java/
│   ├── pom.xml
│   └── mvnw.cmd
├── frontend/
│   ├── src/
│   │   ├── api/                 # Axios, CSRF and authentication API
│   │   ├── assets/
│   │   ├── components/common/   # Reusable controls and feedback
│   │   ├── components/layout/   # Navbar and Footer
│   │   ├── context/             # AuthContext
│   │   ├── hooks/               # useAuth
│   │   ├── pages/auth/
│   │   ├── pages/customer/
│   │   ├── pages/admin/
│   │   ├── routes/
│   │   ├── styles/
│   │   ├── utils/
│   │   ├── App.jsx
│   │   ├── main.jsx
│   │   └── index.css
│   ├── package.json
│   ├── package-lock.json
│   └── vite.config.js
├── docs/
│   ├── ARCHITECTURE.md
│   ├── AUTHENTICATION.md
│   ├── DATABASE-DESIGN.md
│   ├── DECISION-LOG.md
│   ├── DEVELOPMENT-ROADMAP.md
│   ├── MASTER-PROMPT.md
│   └── PROGRESS.md
├── AGENTS.md
├── README.md
└── .gitignore
```

This is a focused architectural tree, not an exhaustive filesystem listing. Future feature files must be added within the existing layers.

## 3. Layer Responsibilities

### Frontend

- React 19, Vite 6, JavaScript ES6+, Bootstrap 5, React Router 7 and Axios.
- Render responsive views using reusable Button, InputField, LoadingSpinner and AlertMessage components.
- Shared orange-based design tokens in `styles/global.css`; authentication styling in `styles/auth.css`.
- Manage navigation, form validation, loading states, errors and authenticated user state.
- AuthContext and useAuth provide shared authentication state; ProtectedRoute checks permitted roles.
- Never treat frontend pricing, order totals, role checks or client validation as authoritative.

### REST controller layer

- Expose REST endpoints, validate DTOs using Bean Validation and delegate business operations to services.
- Use the existing `ApiResponse<T>` envelope: success, message, status and data.
- Authentication controller is implemented. Restaurant, food, cart, profile, checkout and order controllers belong to later phases.
- Do not expose JPA entities or password hashes directly as API responses.

### Service layer

- AuthService implements registration, authentication and current-user lookup.
- Future services must enforce one restaurant per cart, food availability, quantity validation, server-calculated totals, valid order transitions, delivery and food snapshots, and resource ownership.
- Use `@Transactional` where atomic operations are required, especially checkout. Do not claim future rules are implemented merely because entities or repository methods exist.

### Repository layer

- Ten Spring Data JPA repository interfaces, one per entity (`User`, `Restaurant`, `Category`, `FoodItem`, `Cart`, `CartItem`, `Order`, `OrderItem`, `RestaurantServiceArea`, `OrderStatusHistory`).
- Keep persistence separate from business logic. Use ownership-scoped retrieval (`findByOwner_Id`, `verifyOwnership`) for owner and customer resources.

### Database layer

MySQL 8.0, database `quickbite_db` (development) and `quickbite_test_db` (isolated test suite), exactly ten application tables:

| Table | Responsibility |
|---|---|
| users | Identity, BCrypt hash, role (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`), active status, address and PIN code |
| restaurants | Restaurant information, nullable unique `owner_id`, `approval_status`, `is_active` suspension, `is_open`, `delivery_fee`, `pin_code` |
| categories | Global food categories |
| food_items | Restaurant menu items, category, price and availability |
| cart | One cart per customer; nullable restaurant for empty cart; `@Version` |
| cart_items | Food quantities, unique cart/food pair; `@Version` |
| orders | Order totals, status, `checkout_request_id`, delivery & fee snapshots, receipt confirmation, `@Version` |
| order_items | Food name and unit price snapshots, quantity and line total |
| restaurant_service_areas | Delivery PIN-code serviceability mapping per restaurant |
| order_status_history | Immutable audit trail of order status transitions |

See [DATABASE-DESIGN.md](DATABASE-DESIGN.md), [schema.sql](../backend/src/main/resources/db/schema.sql), and [V2__fc04_ten_table_upgrade.sql](../backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql).

- Option B: non-destructive `CREATE TABLE IF NOT EXISTS` initialization using `spring.sql.init.mode=${SQL_INIT_MODE:always}`, followed by Hibernate `spring.jpa.hibernate.ddl-auto=${JPA_DDL_AUTO:validate}`.
- No Flyway or destructive automatic schema generation in the approved architecture.
- Monetary values use `BigDecimal` and `DECIMAL(10,2)`. Historical orders retain delivery and food snapshots.
- Roles: `CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`. Approval statuses: `PENDING`, `APPROVED`, `REJECTED`. Order statuses: `PLACED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`, `REJECTED`.
- One-restaurant-per-cart enforcement requires Phase 8 service logic; foreign keys alone do not guarantee it.
- No new tables or schema changes without developer approval.

## 4. Security & Configuration Strategy

Spring Security is implemented, using server-side HTTP sessions rather than JWT or external identity providers.

- BCryptPasswordEncoder strength 10; database-backed CustomUserDetailsService and explicit authentication provider.
- Public registration assigns CUSTOMER and active=true server-side; no public admin registration.
- Session fixation protection, explicit security context persistence, session invalidation on logout.
- Session-backed CSRF protection with X-CSRF-TOKEN header; token refreshed after login/logout, held in frontend module memory.
- Axios base URL `http://localhost:8080/api`, `withCredentials: true`, timeout 15000 ms. Browser manages session cookies; no authentication tokens in localStorage.
- Local CORS permits only `http://localhost:5173` for `/api/**` with credentials and approved methods/headers.
- Backend authorization is authoritative. Method security enabled; unmatched requests denied by default.
- Standard JSON 401/403 responses; framework CORS rejection may differ.

| API access | Rule |
|---|---|
| GET | /api/auth/csrf | Public |
| POST | /api/auth/register, /api/auth/register-owner, /api/auth/login | Public + CSRF |
| GET | /api/auth/me | Authenticated |
| POST | /api/auth/logout | Authenticated + CSRF |
| GET | /api/restaurants/**, /api/categories/**, /api/food-items/** | Public |
| /api/owner/** | RESTAURANT_OWNER |
| /api/admin/** | ADMIN |
| /api/cart/**, /api/customer/**, /api/profile/**, /api/checkout/**, /api/orders/** | CUSTOMER |
| Other requests | Denied by default |

Future API access rules do not imply completed business endpoints. See [AUTHENTICATION.md](AUTHENTICATION.md) for the detailed contract.

### Configuration and secrets

`backend/src/main/resources/application.properties` uses environment-variable configuration including DB_URL, DB_USERNAME, DB_PASSWORD, SERVER_PORT, JPA_DDL_AUTO and JPA_SHOW_SQL. The local profile uses a Git-ignored `application-local.properties` for local credentials. Never commit actual passwords, session identifiers, live CSRF tokens or personal account details. Verify exclusions before the first Git commit.

## 5. Implemented Frontend Authentication Flow

```text
App initialization → AuthContext → GET /api/auth/me
  200 → authenticated user and role-aware navigation
  401 → guest state
  network failure → session verification error / manual retry

Registration → validate → fetch CSRF → POST /api/auth/register
  201 → login page with success notification

Login → validate → fetch CSRF → POST /api/auth/login
  200 → session established → refresh CSRF → role dashboard

Logout → POST /api/auth/logout with CSRF
  success → clear user state → refresh CSRF → login notification
```

`axiosClient.js`, `csrfService.js` and `authApi.js` separate HTTP configuration, token lifecycle and API calls. AuthContext validates user responses, tracks request versions and locks overlapping authentication operations within the provider. Failed writes are not automatically replayed. Stale CSRF failures require explicit retry; network failures may leave the server-side outcome uncertain.

| Frontend route | Access |
|---|---|
| / | Public |
| /login, /register, /register-owner | Guest; authenticated users redirected by role |
| /customer | CUSTOMER |
| /owner | RESTAURANT_OWNER |
| /admin, /admin/restaurants, /admin/restaurants/new, /admin/restaurants/:id/edit, /admin/users | ADMIN |
| /restaurants, /restaurants/:id | Public |
| /unauthorized | Public error page |
| * | Not-found page |

CustomerHome and AdminHome are authentication verification placeholders, not completed business dashboards. Logout notification is in memory and need not survive a full reload.

## 6. Implementation and Verification Status

| Phase | Status |
|---|---|
| 1 — Project Initialization | Completed |
| 2 — Database Schema & Domain Modeling | Completed |
| 3 — Backend Foundation & Repositories | Completed |
| 4 — Authentication & Spring Security | Completed |
| 5 — React Authentication UI | Completed |
| 6 — Restaurant Management | Completed (published `ccaf64b`) |
| 7–15 | Pending |

Historical Phase 5 verification (2026-12-16; newer Phase 6 regression: 112/112):

- Backend clean test: 83 passed, zero failures, errors or skipped tests; 33 production Java files and 12 test files.
- Backend startup: Java 21.0.11, Spring Boot 4.2.0, Hibernate 7.4.15.Final, Tomcat 11.0.27, MySQL 8.0.46, eight repositories, port 8080, 15.453 seconds.
- Frontend production build: Vite 6.4.6, 122 modules, 6.33 seconds; generated dist assets verified.
- Developer-confirmed manual browser checks covered registration, customer/admin login, session restoration, role restrictions, logout, CSRF recovery, duplicate submission protection and responsive layouts.
- Automated backend results and manual frontend checks are distinct; test counts are not code coverage. Production deployment was not performed.

## 7. Architecture Guardrails and Remaining Work

- Preserve the approved monolith, Java 21/Spring Boot/MySQL and React/Vite JavaScript stack, eight tables and 15-phase roadmap.
- No TypeScript, Redux, Next.js, microservices, Docker, JWT, paid APIs or external authentication providers without explicit approval.
- Keep the existing DTO, response, exception, repository and security foundations; extend by feature rather than regenerate working code.
- Dedicated test database, automated frontend tests, formal accessibility review, production HTTPS/cookie settings, rate limiting, session revocation, controlled production admin provisioning and broader security review remain pending.
- Local admin verification used a controlled development-only role update; it is not a production provisioning mechanism.
- Additional development expenditure: ₹0. Free tools may have usage limits.
- Read the continuity documents before each phase; update progress and decision log after verified work. See [DEVELOPMENT-ROADMAP.md](DEVELOPMENT-ROADMAP.md), [PROGRESS.md](PROGRESS.md), [DECISION-LOG.md](DECISION-LOG.md) and [MASTER-PROMPT.md](MASTER-PROMPT.md).
- Phase 6 was completed and published. Phase 7 is next and requires inspecting the existing category/food-item schema and repositories.
