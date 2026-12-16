# AGENTS.md — QuickBite Development Guidelines

Mandatory instructions for every AI coding agent and developer working on QuickBite. Last updated: 2026-12-16.

## 1. Project Overview

- Project: QuickBite — Full Stack Food Delivery Web Application.
- Purpose: Intermediate Java Full Stack capstone and professional portfolio project.
- Schedule: Seven-day development target, not a guaranteed deadline.
- Additional development budget: ₹0. Use free local tooling; free AI quotas may be limited.
- Inspiration: Swiggy and Zomato domain workflows, with original branding, UI, assets and code.
- Continue the existing project; do not restart from scratch.

## 2. Approved Technology Stack

| Layer | Approved technologies |
|---|---|
| Frontend | React 19, Vite 6, JavaScript ES6+, HTML5, CSS3, Bootstrap 5, React Router 7, Axios |
| Backend | Java 21, Spring Boot 4.2.0, Spring MVC (spring-boot-starter-webmvc), Spring Security, Spring Data JPA, Hibernate, Jakarta Bean Validation, REST APIs |
| Database | MySQL 8.0+, mysql-connector-j |
| Build and testing | Maven Wrapper (mvnw / mvnw.cmd), Spring Boot Test starters, npm |
| Development | Existing IDE, Antigravity when quota permits, PowerShell, MySQL Workbench, Git, GitHub, free API testing tools |

Preserve existing compatible dependencies and lockfiles. Do not introduce TypeScript, Redux, Next.js, microservices, Docker, JWT, OAuth, external authentication providers, paid services or unapproved dependencies. Propose any exception separately and obtain explicit developer approval.

## 3. Approved Architecture

```text
React Frontend → Axios → Spring Security Filter Chain
    → REST Controller → Service → Repository
    → Spring Data JPA / Hibernate → MySQL
```

- Frontend: responsive UI, reusable components, client-side navigation and API integration. Never treat client-side pricing or authorization as authoritative.
- Controllers: HTTP request/response handling, DTO validation and delegation. No direct repository calls or business logic. Preserve the existing authentication controller's session lifecycle responsibilities.
- Services: business rules, transactions, ownership checks and calculations. Use @Transactional where needed.
- Repositories: Spring Data JPA interfaces for persistence only. Inspect actual entity properties before writing derived queries.
- Entities: preserve com.quickbite.entity and the approved schema.
- DTOs: feature-specific packages, Java records where appropriate, Bean Validation, no password fields in responses.
- API responses: preserve ApiResponse<T> (success, message, status, data) and existing global exception handling.
- Database: exactly eight application tables in quickbite_db: users, restaurants, categories, food_items, cart, cart_items, orders, order_items.
- Schema: backend/src/main/resources/db/schema.sql, non-destructive CREATE TABLE IF NOT EXISTS, SQL initialization before Hibernate ddl-auto=validate. No Flyway or destructive create/create-drop.
- Use BigDecimal for monetary calculations. Preserve existing constraints, relationships and historical order snapshots.
- Follow [DATABASE-DESIGN.md](docs/DATABASE-DESIGN.md), [ARCHITECTURE.md](docs/ARCHITECTURE.md) and the frozen [15-phase roadmap](docs/DEVELOPMENT-ROADMAP.md).

## 4. Core Business Rules (Non-Negotiable)

1. A cart can contain food items from only one restaurant. Enforce this in the service layer in Phase 8; a foreign key alone is insufficient.
2. Unavailable food items cannot be added to the cart. Revalidate availability at checkout.
3. Food quantity must be validated on the backend, with frontend validation for usability.
4. Order totals must be calculated and validated on the backend.
5. Orders must follow valid status transitions.
6. Delivery addresses must be preserved as order snapshots. Preserve delivery name and phone and historical food name and unit price as well. The default address remains in users.address; no separate address table.
7. Users must never access another user's private information or orders. Enforce ownership server-side.
8. Passwords must never be stored as plain text.

Preserve CUSTOMER and ADMIN roles and PLACED, CONFIRMED, PREPARING, OUT_FOR_DELIVERY, DELIVERED, CANCELLED order statuses. Do not treat pending business rules as already implemented. Do not add bonus features that delay the core build.

## 5. Permanent AI Development Rules

1. Follow one phase at a time; stop after each phase and wait for explicit developer approval.
2. Do not generate the entire application in one response.
3. Read AGENTS.md and docs/PROGRESS.md before each task; read all continuity documents before a new phase.
4. Preserve approved architecture and business rules.
5. Do not unnecessarily regenerate working code.
6. Do not delete or overwrite existing files without justification; preserve historical records.
7. Ask approval before introducing technologies, dependencies or scope changes.
8. Inspect only relevant files; avoid repeated whole-project scans.
9. Keep explanations beginner-friendly and code maintainable, secure and appropriate for an intermediate capstone.
10. Explain important implementation decisions and disclose assumptions and limitations.
11. Update progress after completed tasks and reconcile documentation at phase checkpoints.
12. Report actual command/test results; never fabricate or assume success.
13. Never expose or hardcode credentials, passwords, tokens or secrets in source files, logs, documentation or commits.
14. Never mark incomplete functionality as completed.
15. Treat actual source files as implementation evidence. If code and approved documentation conflict, report the conflict and resolve it explicitly; do not silently change architecture.
16. Never rely on AI conversation memory as the only record of project decisions.
17. Continue manual development if AI coding quotas are exhausted. Do not purchase tools or subscriptions.

## 6. Existing Authentication and Frontend Contracts

Phases 4–5 established server-side HTTP session authentication. Preserve the existing implementation unless a verified defect requires correction.

- BCrypt strength 10; normalized email; never trim passwords; enforce the existing password length and UTF-8 byte limits.
- Public registration creates active CUSTOMER accounts only. No automatic login after registration or public administrator registration.
- Use existing AuthService, AuthController, CustomUserDetailsService, SecurityConfig and security error handlers.
- Preserve HttpSessionSecurityContextRepository, explicit context persistence, session fixation protection and session invalidation on logout.
- Keep CSRF enabled using HttpSessionCsrfTokenRepository and X-CSRF-TOKEN. Fetch the token before protected writes and refresh after login/logout. Never persist live tokens in browser storage or documentation.
- Preserve local credentialed CORS for http://localhost:5173 and Axios base URL http://localhost:8080/api, withCredentials: true, timeout 15000 ms.
- Preserve public GET restaurant/category/food-item routes, ADMIN-only /api/admin/** and CUSTOMER-only cart/customer/profile/checkout/orders routes. Unlisted requests are denied by default. Backend authorization is authoritative.

| Method | Endpoint | Successful status |
|---|---|---|
| GET | /api/auth/csrf | 200 |
| POST | /api/auth/register | 201 |
| POST | /api/auth/login | 200 |
| GET | /api/auth/me | 200 |
| POST | /api/auth/logout | 200 |

Reuse frontend/src/api/axiosClient.js, csrfService.js and authApi.js; context/AuthContext.jsx; hooks/useAuth.js; routes/ProtectedRoute.jsx and AppRoutes.jsx; existing Navbar, Footer, Button, InputField, LoadingSpinner and AlertMessage. Preserve the orange design system in styles/global.css and auth.css.

Maintain in-memory CSRF caching, stale-request protection, session restoration through /auth/me, operation locking, role-aware routing and explicit error recovery. Do not automatically replay failed authentication writes. Frontend route guards are UX controls, not security boundaries. CustomerHome and AdminHome are placeholders until their business functionality is implemented.

See [AUTHENTICATION.md](docs/AUTHENTICATION.md) for the detailed contract.

## 7. Continuity and File Update Workflow

Before beginning a new phase, read these files:

1. AGENTS.md
2. README.md
3. docs/MASTER-PROMPT.md
4. docs/ARCHITECTURE.md
5. docs/DATABASE-DESIGN.md
6. docs/DEVELOPMENT-ROADMAP.md
7. docs/PROGRESS.md
8. docs/DECISION-LOG.md
9. docs/AUTHENTICATION.md

Use PROGRESS.md's latest checkpoint for current status, DECISION-LOG.md for historical decisions and the master specification for approved requirements. Preserve the 15-phase sequence.

For each implementation step, identify relevant files, inspect existing code, explain the intended change, provide the implementation, and verify the result before proceeding. For manual development, provide simple PowerShell file-creation commands when needed, then complete replacement code for modified files. For documentation, request the complete existing file and return a complete updated downloadable replacement whenever possible. Preserve historical evidence and reconcile outdated current-status statements. Avoid unnecessary repeated terminal inspections; use commands when actual runtime, database, build or Git verification requires them. Do not request secret-bearing configuration files.

## 8. Verification, Credentials and Git

- Use the existing Maven Wrapper and npm lockfile. Run relevant tests and verify actual outputs before closing a phase.
- Local backend: port 8080. Frontend: port 5173. Use localhost consistently; prefer npm run dev -- --strictPort for local development.
- Keep application-local.properties and .env secrets excluded from Git. Never print their contents. Verify exclusions before staging or committing.
- Exclude node_modules, target, dist and local IDE artifacts as appropriate. Preserve source files, schema, tests, lockfiles and documentation.
- Do not run destructive SQL, delete user data, reset Git history, or force-push without explicit approval.
- Verify staged content for credentials and personal data before a local commit. Do not push or publish without approval.
- Distinguish automated test results, manual browser checks and unverified claims. Test count is not code coverage.
- Production deployment, formal accessibility testing, dedicated test database, rate limiting, production cookie/TLS settings, session revocation and production admin provisioning remain future review items.

## 9. Current Handoff (2026-12-16)

- Phases 1–4: completed.
- Phase 5 — React Authentication UI: technically completed, 15/16 steps complete; documentation and final local Git checkpoint pending.
- Latest verified backend regression: 83 tests passed, zero failures/errors/skips. Backend startup and frontend production build successful.
- Eight tables, eight JPA entities, eight repositories, 29 custom repository methods and five authentication endpoints preserved.
- Local customer/admin authentication and session/CSRF integration verified within Phase 5 scope; not a claim of production readiness.
- Next phase: Phase 6 — Restaurant Management, only after Phase 5 closure and explicit developer approval.
- Additional expenditure: ₹0.

This dated handoff is historical once superseded by the latest verified checkpoint in docs/PROGRESS.md. Do not use it to restart completed work.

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
