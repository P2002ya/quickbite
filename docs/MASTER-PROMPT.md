# QuickBite — Master Project Specification

Current status: see [PROGRESS.md](PROGRESS.md).

**Last updated:** 2026-12-17 — Foundation Correction (FC-01–FC-12)

## 1. Project Context

- **Project Name:** QuickBite
- **Project Type:** Full Stack Food Delivery Web Application
- **Level:** Intermediate Java Full Stack portfolio capstone.
- **Development Approach:** Incremental, phased development from scratch across a seven-day target schedule, not a guaranteed deadline.
- **Inspiration:** Established food delivery platforms such as Swiggy and Zomato for domain workflow inspiration, with original branding, UI, assets and code.
- **Additional development budget:** ₹0. Use free local tooling; do not require paid APIs, agents or subscriptions. Continue manually if AI quotas are exhausted.

---

## 2. Approved Technology Stack

| Layer | Technologies |
|---|---|
| Frontend | React 19, Vite 6, JavaScript ES6+, HTML5, CSS3, Bootstrap 5, React Router 7, Axios |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC, Spring Security, Spring Data JPA, Hibernate, REST APIs, Maven Wrapper |
| Database | MySQL 8.0 |
| Tooling | Antigravity, Git, GitHub, Postman (optional free usage), MySQL Workbench, PowerShell |

**Explicit exclusions unless separately approved:** TypeScript, Redux, Next.js, microservices, Docker, JWT, OAuth, external authentication providers, paid services and APIs. Do not add dependencies without a demonstrated need and developer approval.

---

## 3. Architecture & Approved Database Model

Layered monolithic architecture with strict separation of concerns:

```text
React Frontend → Axios → Spring Security Filter Chain
    → REST Controller → Service → Repository
    → Spring Data JPA / Hibernate → MySQL
```

- **Ten approved tables (`quickbite_db` / `quickbite_test_db`):** `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, `restaurant_service_areas`, `order_status_history`. See [DATABASE-DESIGN.md](DATABASE-DESIGN.md).
- **Schema management:** Version-controlled, non-destructive [db/schema.sql](../backend/src/main/resources/db/schema.sql) for fresh installs and [V2__fc04_ten_table_upgrade.sql](../backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql) for existing `quickbite_db` upgrades, executed before Hibernate `ddl-auto=validate`. No Flyway or destructive `create`/`create-drop`.
- **Delivery address:** Store the current address and optional `pin_code` in `users`; no separate delivery-address table. Preserve `delivery_name`, `delivery_phone`, `delivery_address`, and `delivery_pin_code` snapshots in `orders`.
- **Order items:** Preserve food name and unit price snapshots. Use Java BigDecimal and SQL DECIMAL for monetary amounts.
- **API contract:** Use ApiResponse<T>, feature-based DTOs, Bean Validation and centralized exception handling. Do not expose persistence entities or password hashes in authentication responses.
- **Service layer:** Enforce business rules, ownership and transaction boundaries; controllers delegate to services.
- **Roadmap:** Preserve the 15 phases and their sequence in [DEVELOPMENT-ROADMAP.md](DEVELOPMENT-ROADMAP.md).

---

## 4. Core scope
Authentication, restaurant browsing/management, categories and food menu/search, cart, profile/address, checkout, order history/status, admin dashboard, responsive UI, testing and final delivery. See roadmap for phase order and progress for implementation status. Reviews, rating submissions, coupons, live maps and payment integrations or mocks are out of scope.

## 5. Mandatory Business Rules

1. A cart can contain food items from only one restaurant; enforce this in the service layer.
2. Unavailable food items cannot be added to the cart.
3. Food quantity must be validated.
4. Order totals must be calculated and validated on the backend.
5. Orders must follow valid status transitions: PLACED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED, REJECTED. Implement permitted transitions in the relevant phase.
6. Delivery addresses must be preserved as order snapshots. Historical food names and prices must not be replaced by current menu values.
7. Users must not access another user's private information or orders. Enforce ownership on the backend.
8. Passwords must never be stored as plain text.
9. Public registration assigns `CUSTOMER` (`/api/auth/register`) or `RESTAURANT_OWNER` (`/api/auth/register-owner`) on the server (`active=true`), never `ADMIN`. `ADMIN` provisioning must be controlled. New owner-submitted restaurants default to `PENDING` approval and require administrator approval before public visibility.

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
