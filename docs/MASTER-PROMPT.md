# QuickBite — Master Project Specification (Frozen V7.0 Alignment)

Current status: see [PROGRESS.md](PROGRESS.md).

**Last updated:** 2026-12-25 — Final Frozen Master Prompt V7.0 & Phase 9A V4 Schema Alignment

## 1. Project Context

- **Project Name:** QuickBite — Intelligent Multi-Restaurant Food Delivery Marketplace (`Smart Meals. Smarter Ordering.`)
- **Project Type:** Full Stack Food Delivery Web Application
- **Level:** Intermediate Java Full Stack portfolio capstone.
- **Development Approach:** Incremental, phased development from scratch across a seven-day target schedule, not a guaranteed deadline.
- **Inspiration:** Established food delivery platforms such as Swiggy and Zomato for domain workflow inspiration, with original branding, UI, assets and code.
- **Additional development budget:** ₹0. Use free local tooling; do not require paid APIs, agents or subscriptions. Continue manually if AI quotas are exhausted.

---

## 2. Approved Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, Vite 6, JavaScript ES6+, HTML5, CSS3, Bootstrap 5, Lucide React, React Router 7, Axios |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security, Spring Data JPA, Hibernate, REST APIs, Mail (`spring-boot-starter-mail` env-configured), Maven Wrapper |
| Database | MySQL 8.0 |
| Tooling | Antigravity, Git, GitHub, Postman (optional free usage), MySQL Workbench, PowerShell |

**Explicit exclusions unless separately approved:** Fourth delivery-agent role, real GPS rider tracking, TypeScript, Redux, Next.js, microservices, Docker, Kafka, JWT, OAuth, paid services and external paid APIs. Do not add dependencies without a demonstrated need and developer approval.

---

## 3. Architecture & Approved Database Model

Layered monolithic architecture with strict separation of concerns:

```text
React Frontend → Axios → Spring Security Filter Chain
    → REST Controller → Service → Repository
    → Spring Data JPA / Hibernate → MySQL
```

- **Sixteen current tables (`quickbite_db` / `quickbite_test_db`):** `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, `restaurant_service_areas`, `order_status_history`, `favorites`, `reviews`, `coupons`, `coupon_redemptions`, `customer_addresses`, `password_reset_tokens`. See [DATABASE-DESIGN.md](DATABASE-DESIGN.md). Any later table addition (e.g., support tickets, payment attempts, audit logs) requires separate V5+ design review & approval.
- **Schema management:** Version-controlled, non-destructive [db/schema.sql](../backend/src/main/resources/db/schema.sql) for fresh installs and [V2__fc04_ten_table_upgrade.sql](../backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql), [V3__fourteen_table_and_ready_status.sql](../backend/src/main/resources/db/migration/V3__fourteen_table_and_ready_status.sql), and [V4__phase9_addresses_and_password_reset.sql](../backend/src/main/resources/db/migration/V4__phase9_addresses_and_password_reset.sql) for existing `quickbite_db` upgrades, executed before Hibernate `ddl-auto=validate`. No Flyway or destructive `create`/`create-drop`.
- **Delivery address & global location:** `customer_addresses` stores multiple saved addresses (`HOME`, `WORK`, `OTHER`) with DB-enforced single default (`default_marker` generated column), while `users.address`/`users.pin_code` stay synchronized with the active default during Phase 9; legacy addresses missing a valid 6-digit PIN are flagged `is_delivery_complete = false` and blocked from checkout until completed. Phase 9B–9C add global location selector, location-aware discovery, and backend cart-level PIN serviceability checks reusing `restaurant_service_areas`. Preserve `delivery_name`, `delivery_phone`, `delivery_address`, and `delivery_pin_code` snapshots in `orders`.
- **Order items, instructions & discounts:** Preserve food name, unit price, coupon code, discount amount, optional cooking/delivery instructions (Phase 10 validation & snapshots), and payment method/status snapshots. Use Java BigDecimal and SQL DECIMAL for monetary amounts.
- **API contract:** Use ApiResponse<T>, feature-based DTOs, Bean Validation and centralized exception handling. Do not expose persistence entities or password hashes in authentication responses.
- **Service layer:** Enforce business rules, ownership and transaction boundaries; controllers delegate to services.
- **Roadmap:** Preserve the 15 phases (and Phase 13A–13G subphases) in [DEVELOPMENT-ROADMAP.md](DEVELOPMENT-ROADMAP.md).

---

## 4. Seven Flagship Systems & Phased Maturity
- **Completed / Foundation Verified (Phases 1–8R & Phase 9A):** Three-role authentication (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`), restaurant onboarding/approval/suspension & PIN serviceability, categories & menu CRUD, Smart Meal Finder, persistent Shopping Cart & Intelligent Cart Guardian (with replacement suggestions), and verified 16-table V4 schema (`customer_addresses`, `password_reset_tokens`, `users.password_updated_at`).
- **Scheduled in Phases 9B–9E:** Global delivery location & discovery (`9B`), backend cart-level PIN serviceability validation (`9C`), profile & multi-address book API/UI (`9D`), and CSPRNG SHA-256 single-use Forgot Password via free env SMTP + credential-timestamp session invalidation (`9E`).
- **Seven Flagship Engineering Systems (Phases 9–13):**
  1. **QuickBite AI Meal Copilot** (`13C`) — provider-independent NL intent parsing + Java validation + DB inventory grounding.
  2. **Intelligent Meal Optimization Engine** (`13D`) — deterministic `BigDecimal` single-restaurant meal-combination algorithm.
  3. **Self-Recovery Cart Guardian** (`8` + `9C`) — restaurant conflict, price-shift, unavailable item swaps, & delivery PIN validation.
  4. **Smart Kitchen Operations Engine** (`11`) — incoming/prep/ready queues, configurable active-order capacity, busy mode, & concurrency control.
  5. **Real-Time Order Intelligence** (`11`) — `READY`/`CONFIRMED` (Accepted) state machine, SSE + polling fallback, delivery confirmation, order support workflow, & smart reorder.
  6. **Restaurant Business Intelligence & Admin Control Center** (`12` + `13F`) — DB-backed analytics, exception/payment-retry reconciliation, & administrative audit trail.
  7. **Personalized Food Discovery Engine** (`13E` + `13G`) — explainable deterministic ranking from preferences, favorites, & verified history + cold-start fallback.
- **Operational & Contact Honesty Rule:** Never fabricate phone numbers, expose owners' private account contacts, invent ratings/opening hours/delivery times, or add dummy support buttons. Never misrepresent deterministic fallback as generative AI, simulated payments as real transactions, or unverified SMTP email as delivered.

## 5. Mandatory Business Rules

1. A cart can contain food items from only one restaurant; enforce this in the service layer.
2. Unavailable food items cannot be added to the cart.
3. Food quantity must be validated.
4. Order totals must be calculated and validated on the backend.
5. Orders must follow valid status transitions: `PLACED`, `CONFIRMED` (displayed as *Accepted* in UI), `PREPARING`, `READY`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`, `REJECTED`. Implement permitted transitions in the relevant phase.
6. Delivery addresses, discounts, and order items must be preserved as historical order snapshots.
7. Users must not access another user's private information or orders. Enforce ownership on the backend.
8. Passwords must never be stored as plain text.
9. Public registration assigns `CUSTOMER` (`/api/auth/register`) or `RESTAURANT_OWNER` (`/api/auth/register-owner`) on the server (`active=true`), never `ADMIN`. `ADMIN` provisioning must be controlled. New owner-submitted restaurants default to `PENDING` approval and require administrator approval before public visibility.
10. Restaurant ratings must reflect only verified review data (no fabricated star ratings); external AI components must validate structured outputs on the backend and never invent menu items or prices.

---

## 6. Security & Configuration Hygiene

- Never hardcode database passwords, API keys or secrets in committed configuration or frontend files. Use environment variables or ignored local overrides (`application-local.properties`, `.env`).
- Never disable Spring Security or CSRF simply to make tests or startup pass.
- Preserve server-side HTTP sessions, BCrypt strength 10, active-user session verification, session fixation protection, explicit SecurityContext persistence and `CUSTOMER`/`RESTAURANT_OWNER`/`ADMIN` authorization.
- Preserve the authentication endpoints: GET `/api/auth/csrf`, POST `/api/auth/register`, POST `/api/auth/register-owner`, POST `/api/auth/login`, GET `/api/auth/me`, POST `/api/auth/logout`, plus `/api/owner/**` (`RESTAURANT_OWNER`) and `/api/admin/**` (`ADMIN`).
- Local frontend origin: `http://localhost:5173`; backend: `http://localhost:8080`. Axios uses base URL `http://localhost:8080/api`, credentials enabled and a 15000 ms timeout.
- Keep CSRF tokens in memory, send the backend-provided header and refresh after login/logout. Do not automatically replay rejected or uncertain authentication writes.
- Restore sessions via `/api/auth/me` using React AuthContext. Frontend route guards are UX controls, not a replacement for backend authorization.
- Do not persist passwords, session identifiers or CSRF tokens in browser storage or project documentation.
- See [AUTHENTICATION.md](AUTHENTICATION.md) for the detailed implemented contract and remaining security limitations.

---

## Development workflow
Follow [AGENTS.md](../AGENTS.md). Current status is maintained in PROGRESS.md only.
