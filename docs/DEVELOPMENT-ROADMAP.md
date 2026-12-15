# QuickBite — Development Roadmap (15-Phase Capstone Plan)

> **Timeline:** 7-Day Intermediate Java Full Stack Capstone Plan  
> **Last Updated:** 2026-12-16  
> **Additional Development Budget:** ₹0  
> **Rule:** Execute one phase at a time; stop after each phase and wait for explicit developer approval.

---

## Consolidated 15-Phase Roadmap

### Phase 1: Project Initialization — COMPLETED

- Environment verification.
- Repository and project directory structure.
- Spring Boot 4.2.0 and React Vite JavaScript setup.
- Git initialization and credential exclusion.
- Local MySQL configuration.
- Backend and frontend startup verification.
- Initial automated test passed.

### Phase 2: Database Schema & Domain Modeling — COMPLETED

- Non-destructive eight-table MySQL schema (`db/schema.sql`).
- Hibernate `ddl-auto=validate`.
- Eight JPA entities and two enums.
- Database design documentation.
- Eight primary keys, ten foreign keys and four additional unique constraints verified.
- Three automated tests passed.
- Standalone backend startup verified.

### Phase 3: Backend Foundation & Repositories — COMPLETED

- Eight Spring Data JPA repositories.
- 29 custom derived repository query methods.
- Standardized generic ApiResponse.
- Custom exceptions and global exception handling.
- Feature-based DTO organization.
- Bean Validation.
- Repository integration testing.
- Historical order snapshot verification.
- 20 automated tests passed.
- Backend startup verified.

### Phase 4: Authentication & Spring Security — COMPLETED

- Customer registration and database-backed login.
- BCrypt password hashing.
- Custom UserDetailsService and AuthenticationManager.
- CUSTOMER and ADMIN role-based authorization.
- Session-based authentication and logout.
- Session fixation protection.
- CORS and CSRF protection.
- Standardized HTTP 401 and 403 responses.
- Five authentication REST endpoints.
- 83 automated tests passed with zero failures, errors or skipped tests.
- Clean Maven build and standalone backend startup verified.
- Browser CSRF and unauthorized-access responses verified.
- Authentication documentation prepared; Phase 5 subsequently approved and implemented.

### Phase 5: React Authentication UI — COMPLETED — LOCAL ACCEPTANCE

- [x] Step 1 — Existing frontend inspection.
- [x] Step 2 — Frontend folder structure.
- [x] Step 3 — QuickBite design system.
- [x] Step 4 — Reusable UI components.
- [x] Step 5 — Axios API client with credentials.
- [x] Step 6 — In-memory CSRF token management and refresh.
- [x] Step 7 — Authentication API service.
- [x] Step 8 — React AuthContext and session restoration.
- [x] Step 9 — React Router configuration.
- [x] Step 10 — Registration page.
- [x] Step 11 — Login page.
- [x] Step 12 — Protected routes and CUSTOMER/ADMIN restrictions.
- [x] Step 13 — Navbar, logout and session restoration.
- [x] Step 14 — Responsive styling, accessibility and error handling.
- [x] Step 15 — Full-stack authentication testing.
- [x] Step 16 — Documentation and completion checkpoint (local acceptance recorded; final documentation commit pending).

Verification on 2026-12-16: 83/83 backend regression tests passed; backend startup in 15.453 seconds; Vite production build successful in 6.33 seconds (122 modules). Customer/admin authentication, session persistence, logout, CSRF recovery and responsive behavior were confirmed through manual browser checklists. Manual checks are not automated frontend tests. Customer and admin dashboards remain placeholders. No new dependencies or paid services introduced.

Do not introduce JWT, Redux, TypeScript or external authentication services.

### Phase 6: Restaurant Management — NEXT (AWAITING FINAL DOCUMENTATION COMMIT AND APPROVAL)

Implement restaurant management within the existing layered architecture, using the existing Restaurant entity and repository. Confirm detailed phase scope before implementation. Do not start Phase 7 or later modules prematurely.

### Phase 7: Categories, Food Items & Search — PENDING

### Phase 8: Shopping Cart — PENDING

### Phase 9: Customer Profile & Delivery Address — PENDING

### Phase 10: Checkout & Order Processing — PENDING

### Phase 11: Order History & Status Management — PENDING

### Phase 12: Admin Dashboard & Management — PENDING

### Phase 13: Full Stack Integration & UI Improvements — PENDING

### Phase 14: Testing, Validation & Security Review — PENDING

### Phase 15: Documentation, GitHub & Final Delivery — PENDING

---

## Seven-Day Development Schedule

| Day | Target Phases | Planned Work |
|---|---|---|
| Day 1 | Phase 1 | Project initialization |
| Day 2 | Phases 2–3 | Database, entities and repositories |
| Day 3 | Phases 4–5 | Authentication, security and React authentication UI |
| Day 4 | Phases 6–8 | Restaurants, categories, food and cart |
| Day 5 | Phases 9–11 | Profile, checkout and orders |
| Day 6 | Phases 12–13 | Admin dashboard and full stack integration |
| Day 7 | Phases 14–15 | Testing, documentation and final delivery |

The seven-day schedule is a development target, not a guaranteed deadline.

---

## Current Verified Project Status

| Metric | Result |
|---|---|
| Total development phases | 15 |
| Fully completed phases (local scope) | 5 |
| Final documentation commit | Pending |
| Phase 5 steps completed | 16/16 (local acceptance) |
| Next phase | Phase 6 — Restaurant Management |
| Production Java source files | 33 |
| Automated test source files | 12 |
| Automated tests passed | 83/83 |
| Test failures | 0 |
| Test errors | 0 |
| Tests skipped | 0 |
| Database tables | 8 |
| JPA entities | 8 |
| JPA repositories | 8 |
| Custom repository query methods | 29 |
| Authentication REST endpoints | 5 |
| Technical decisions prepared | 48 (DEC-001 through DEC-048) |
| Frontend production build | Successful |
| Local Git checkpoint | d1829f5 (main; 93 files, 14,269 insertions) |
| Working tree at initial checkpoint | Clean |
| GitHub publication | Not performed |
| Additional expenditure | ₹0 |

Phase counts are milestone counts, not estimates of total development effort. Local authentication verification does not establish production readiness. Automated frontend tests, dedicated test database isolation, formal accessibility review and production security hardening remain pending.

---

## Frozen Architecture Rules

- Preserve Java 21, Spring Boot, Spring MVC, Spring Data JPA, Hibernate, Spring Security and MySQL.
- Preserve React, Vite, JavaScript, Bootstrap, Axios and React Router.
- Preserve the Controller → Service → Repository → JPA/Hibernate → MySQL architecture.
- Preserve exactly eight application database tables.
- Preserve non-destructive SQL schema initialization and Hibernate validation.
- Preserve standardized API responses and global exception handling.
- Preserve session-based authentication, BCrypt, CORS and CSRF protection.
- Preserve CUSTOMER and ADMIN roles.
- Do not expose or commit database credentials.
- Do not regenerate working code unnecessarily.
- Do not change approved architectural decisions without explicit developer approval.

---

## Out of Scope for Core Build (Must Be Proposed Separately)

Additional or bonus features must not delay core application delivery and require separate approval:

- Reviews and ratings submission.
- Coupons and promotional systems.
- Live map tracking.
- Online payment gateway integrations or mocks.
- Microservices.
- Docker.
- TypeScript.
- Redux.
- Next.js.
- JWT or OAuth authentication.
- Paid APIs, services or additional subscriptions.

---

## Project Continuity Requirements

Before beginning any new phase, read:

1. AGENTS.md
2. README.md
3. docs/MASTER-PROMPT.md
4. docs/ARCHITECTURE.md
5. docs/DATABASE-DESIGN.md
6. docs/DEVELOPMENT-ROADMAP.md
7. docs/PROGRESS.md
8. docs/DECISION-LOG.md
9. docs/AUTHENTICATION.md

Continue from the last verified checkpoint.

Use existing source files as the implementation source of truth. Never assume an AI coding agent remembers previous conversations.

Update progress and technical decision documentation after each phase. Prefer reviewing complete existing documentation files and providing complete replacements, preserving historical evidence and decisions. Use terminal verification where necessary for actual runtime, security and Git checks.

Do not mark a phase completed without implementation, testing, verification and documentation.

---

## Exact Next Action

Phases 1–5 are completed within their local acceptance scope. Final documentation commit remains pending.

Save the final PROGRESS.md, DECISION-LOG.md and DEVELOPMENT-ROADMAP.md replacements, then create a documentation-only local commit and verify a clean working tree. The initial local checkpoint d1829f5 was verified. Git exclusions and the main database password placeholder were checked; the broader credential review remains incomplete. Complete that review before public publication. Do not push to GitHub without approval.

Begin Phase 6 — Restaurant Management only after Phase 5 closure and explicit developer approval.

Preserve the existing authentication backend, frontend integration, eight-table database and approved architecture.
