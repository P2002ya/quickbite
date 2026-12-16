# QuickBite — Master Project Specification

**Last updated:** 2026-12-16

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

- **Eight approved tables (`quickbite_db`):** `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`. See [DATABASE-DESIGN.md](DATABASE-DESIGN.md).
- **Schema management:** Version-controlled, non-destructive [db/schema.sql](../backend/src/main/resources/db/schema.sql), executed before Hibernate `ddl-auto=validate`. No Flyway or destructive `create`/`create-drop`.
- **Delivery address:** Store the current address in `users.address`; no separate delivery-address table. Preserve delivery name, phone and address snapshots in `orders`.
- **Order items:** Preserve food name and unit price snapshots. Use Java BigDecimal and SQL DECIMAL for monetary amounts.
- **API contract:** Use ApiResponse<T>, feature-based DTOs, Bean Validation and centralized exception handling. Do not expose persistence entities or password hashes in authentication responses.
- **Service layer:** Enforce business rules, ownership and transaction boundaries; controllers delegate to services.
- **Roadmap:** Preserve the 15 phases and their sequence in [DEVELOPMENT-ROADMAP.md](DEVELOPMENT-ROADMAP.md).

---

## 4. Core Modules and Implementation Status

| Module | Status at Phase 5 technical checkpoint |
|---|---|
| User registration | Implemented and locally verified |
| User login and logout | Implemented and locally verified |
| Session restoration and CUSTOMER/ADMIN route protection | Implemented and locally verified |
| Restaurant browsing and management | Pending — Phase 6 |
| Food menu, categories, search and availability | Pending — Phase 7 |
| Shopping cart and quantity management | Pending — Phase 8 |
| Customer profile and delivery address management | Pending — Phase 9 |
| Checkout and order placement | Pending — Phase 10 |
| Order history and status management | Pending — Phase 11 |
| Admin dashboard and management | Pending — Phase 12 |
| Responsive frontend | Authentication UI implemented; remaining views pending, integration in Phase 13 |
| Testing and security review | Ongoing; comprehensive review in Phase 14 |
| Documentation, GitHub and final delivery | Ongoing; final delivery in Phase 15 |

Customer and admin home pages are authentication verification placeholders, not complete dashboards. Additional features must be proposed separately and must not delay the core application. Reviews, rating submissions, coupons, live maps and payment gateway integrations or mocks remain outside the approved core scope.

---

## 5. Mandatory Business Rules

1. A cart can contain food items from only one restaurant; enforce this in the service layer.
2. Unavailable food items cannot be added to the cart.
3. Food quantity must be validated.
4. Order totals must be calculated and validated on the backend.
5. Orders must follow valid status transitions: PLACED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED. Implement permitted transitions in the relevant phase.
6. Delivery addresses must be preserved as order snapshots. Historical food names and prices must not be replaced by current menu values.
7. Users must not access another user's private information or orders. Enforce ownership on the backend.
8. Passwords must never be stored as plain text.
9. Public registration assigns CUSTOMER and active=true on the server. ADMIN provisioning must be controlled.

---

## 6. Security & Configuration Hygiene

- Never hardcode database passwords, API keys or secrets in committed configuration or frontend files. Use environment variables or ignored local overrides (`application-local.properties`, `.env`).
- Never disable Spring Security or CSRF simply to make tests or startup pass.
- Preserve server-side HTTP sessions, BCrypt strength 10, session fixation protection, explicit SecurityContext persistence and CUSTOMER/ADMIN authorization.
- Preserve the five authentication endpoints: GET `/api/auth/csrf`, POST `/api/auth/register`, POST `/api/auth/login`, GET `/api/auth/me`, POST `/api/auth/logout`.
- Local frontend origin: `http://localhost:5173`; backend: `http://localhost:8080`. Axios uses base URL `http://localhost:8080/api`, credentials enabled and a 15000 ms timeout.
- Keep CSRF tokens in memory, send the backend-provided header and refresh after login/logout. Do not automatically replay rejected or uncertain authentication writes.
- Restore sessions via `/api/auth/me` using React AuthContext. Frontend route guards are UX controls, not a replacement for backend authorization.
- Do not persist passwords, session identifiers or CSRF tokens in browser storage or project documentation.
- See [AUTHENTICATION.md](AUTHENTICATION.md) for the detailed implemented contract and remaining security limitations.

---

## 7. Permanent Development and Continuity Rules

Before starting a phase, read [AGENTS.md](../AGENTS.md), [README.md](../README.md), this specification, [ARCHITECTURE.md](ARCHITECTURE.md), [DATABASE-DESIGN.md](DATABASE-DESIGN.md), [DEVELOPMENT-ROADMAP.md](DEVELOPMENT-ROADMAP.md), [PROGRESS.md](PROGRESS.md), [DECISION-LOG.md](DECISION-LOG.md) and [AUTHENTICATION.md](AUTHENTICATION.md).

- Use actual source files as the implementation source of truth and the latest verified progress checkpoint for current status.
- Never rely on an AI agent remembering earlier conversations. Inspect existing implementation before generating code.
- Execute one approved phase at a time. Provide its scope, file structure, implementation steps, verification and documentation checkpoint. Stop before starting the next phase until the developer explicitly approves.
- Preserve working code, existing architectural decisions and the eight-table schema. Raise conflicts or proposed changes before implementation; never silently redesign the project.
- For manual development, provide beginner-friendly instructions, file creation commands when needed and complete replacement code for edited files.
- For documentation updates, request the complete existing file and return a complete updated replacement, preserving historical evidence. Avoid unnecessary terminal inspection commands; use commands when needed for actual build, runtime, database or Git verification.
- Record verified results, failures, limitations and decisions in PROGRESS.md and DECISION-LOG.md. Distinguish automated tests from developer-confirmed manual checks. Never fabricate verification or mark unfinished features complete.
- Keep credentials, local configuration and generated build artifacts out of Git. Verify exclusions before committing. Do not push without approval.

---

## 8. Current Handoff

Phases 1–4 are completed. Phase 5 authentication UI implementation and local integration verification are technically complete (15/16 steps); documentation closure and local Git checkpoint remain pending at this handoff. Latest backend regression: 83 tests passed, zero failures, errors or skipped tests. Frontend production build succeeded. No production deployment is claimed.

Phase 6 — Restaurant Management is next, only after the Phase 5 completion gate and explicit developer approval. Consult the latest PROGRESS.md and DEVELOPMENT-ROADMAP.md rather than treating this dated handoff as a permanent status.

Production HTTPS and cookie configuration, rate limiting, session revocation, controlled production admin provisioning, dedicated test database, automated frontend tests and broader security/accessibility review remain pending. No new paid tooling or architecture changes are authorized by this document.

## Mandatory GitHub Synchronization Rules — Approved 2026-12-16

1. Preserve the existing Git history, architecture, database, security rules and 15-phase roadmap. Never force-push or reset history without approval.
2. Verify the Git branch, remote and GitHub repository before each phase.
3. Before completing a phase, verify backend tests, frontend build, integration, responsive UI and working images.
4. Update PROGRESS.md, DECISION-LOG.md and relevant documentation. Update README.md only when necessary.
5. Review Git changes and check for secrets before committing.
6. Stage verified changes, commit locally and verify the working tree.
7. Request explicit approval before pushing to GitHub.
8. Fetch remote changes and resolve conflicts safely before pushing. Never force-push by default.
9. Verify GitHub synchronization after pushing.
10. Provide a phase completion report and wait for approval before starting the next phase.

Repository: https://github.com/P2002ya/quickbite

These rules supplement all existing instructions.
