# QuickBite — Decision index

Full original rationale and evidence: [Phase 1–6 decisions](archive/PHASE-1-6-DECISIONS.md). Earlier handoffs are historical. The master specification and technical contracts remain authoritative.

- DEC-001: Approved Tech Stack & Free Local Tooling (2026-12-14)
- DEC-002: Spring Boot Parent Version Correction (`4.2.0.RELEASE` -> `4.2.0`) (2026-12-14)
- DEC-003: Maven Wrapper vs Global Maven & `JAVA_HOME` (2026-12-14)
- DEC-004: Secure MySQL Configuration via Environment Variables (2026-12-14)
- DEC-005: No Premature Entities, Tables, or Security Bypass (2026-12-14)
- DEC-006: Local Spring Profile (`local`) & Verified MySQL Connectivity (2026-12-14)
- DEC-007: Approved 8-Table Database Architecture & 15-Phase Roadmap (2026-12-14)
- DEC-008: Option B Schema Management & Controlled JPA Cascades (2026-12-14)
- DEC-009: Manual Development After AI Agent Quota Exhaustion (2026-12-15)
- DEC-010: Spring Data JPA Repository Architecture (2026-12-15)
- DEC-011: Standardized API Response and Exception Handling (2026-12-15)
- DEC-012: Feature-Based DTO Organization (2026-12-15)
- DEC-013: Transactional Repository Integration Testing (2026-12-15)
- DEC-014: Cart Row Count Versus Total Quantity (2026-12-15)
- DEC-015: Historical Order Snapshot Verification (2026-12-15)
- DEC-016: Phase 3 Testing and Backend Startup Checkpoint (2026-12-15)
- DEC-017: Phase 3 Architecture Freeze and Phase 4 Boundary (2026-12-15)
- DEC-018: Session-based authentication architecture (2026-12-15)
- DEC-019: Registration and credential validation (2026-12-15)
- DEC-020: BCrypt password hashing (2026-12-15)
- DEC-021: Database-backed authentication provider (2026-12-15)
- DEC-022: Customer registration and privilege protection (2026-12-15)
- DEC-023: Authentication REST API contract (2026-12-15)
- DEC-024: Session persistence and fixation protection (2026-12-15)
- DEC-025: CSRF protection and token lifecycle (2026-12-15)
- DEC-026: Restricted CORS configuration (2026-12-15)
- DEC-027: Role-based access control (2026-12-15)
- DEC-028: Standardized security error responses (2026-12-15)
- DEC-029: Spring Security authority test correction (2026-12-15)
- DEC-030: MockMvc session fixation test correction (2026-12-15)
- DEC-031: Final Phase 4 verification results (2026-12-15)
- DEC-032: Architecture preservation and Phase 5 boundary (2026-12-15)
- DEC-033: Frontend structure and dependency freeze (2026-12-16)
- DEC-034: Shared design system and reusable components (2026-12-16)
- DEC-035: Credentialed Axios client (2026-12-16)
- DEC-036: In-memory CSRF lifecycle (2026-12-16)
- DEC-037: React authentication context (2026-12-16)
- DEC-038: Registration and login forms (2026-12-16)
- DEC-039: Role-aware routing and navigation (2026-12-16)
- DEC-040: Logout notification and session restoration (2026-12-16)
- DEC-041: Responsive application shell and accessibility (2026-12-16)
- DEC-042: Error recovery and duplicate submission protection (2026-12-16)
- DEC-043: Controlled local administrator verification (2026-12-16)
- DEC-044: Phase 5 final integration evidence (2026-12-16)
- DEC-045: Documentation continuity and complete-file workflow (2026-12-16)
- DEC-046: Phase 5 completion boundary and pending Git checkpoint (2026-12-16)
- DEC-047: Local Git checkpoint and limited credential verification (2026-12-16)
- DEC-048: Phase 5 local acceptance and Phase 6 handoff (2026-12-16)

## Phase 6
Existing Restaurant entity/repository, eight tables, layered architecture, public browse and admin writes with sessions/CSRF; reusable forms/cards and local illustrative images with fallback; no image uploads or paid APIs.

## Documentation workflow change
Use AGENTS.md lightweight workflow instead of DEC-045 full-document replacement. Preserve history and technical contracts. Record future material decisions only.

## FC-03 / FC-04 / FC-05 — Three-Role & Ten-Table Foundation Upgrade (2026-12-17)
- **Approved Architecture:** Upgraded from 2 roles (`CUSTOMER`, `ADMIN`) and 8 tables to **3 roles** (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`) and **10 tables** (adding `restaurant_service_areas` and `order_status_history`). Added `ApprovalStatus` (`PENDING`, `APPROVED`, `REJECTED`), `OrderStatus.REJECTED`, `users.pin_code`, restaurant ownership (`owner_id` nullable `UNIQUE` FK), delivery fee, suspension (`is_active`), `@Version` optimistic locking, checkout idempotency (`checkout_request_id`), delivery PIN/fee snapshots, and customer delivery receipt confirmation.
- **Legacy Data & Migration:** Verified pre-migration backup (`C:\Users\Dell\quickbite_backups\quickbite_db_pre_fc04_20261217_163656.sql`) via restore test. Executed non-destructive [V2__fc04_ten_table_upgrade.sql](file:///c:/Users/Dell/eclipse-workspace/QuikeBite/backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql) on `quickbite_db`, preserving all 5 users and targeted-backfilling only legacy restaurant IDs `118–121` to `APPROVED` while keeping `PENDING` default for new submissions. Updated [schema.sql](file:///c:/Users/Dell/eclipse-workspace/QuikeBite/backend/src/main/resources/db/schema.sql) for fresh installations.
- **Test Isolation & Verification:** Created `quickbite_test_db` and configured Spring `test` profile (`application-test.properties` + Git-ignored `application-test-local.properties` + Maven Surefire default). Verified `.\mvnw.cmd clean test` (`117/117` passed against `quickbite_test_db`) and `npm run build` (`135` modules). Full document reconciliation deferred to FC-12.

## FC-06 to FC-10 — Three-Role Security, Onboarding, Governance & React Integration (2026-12-17)
- **Role & Ownership Enforcement:** `SecurityConfig` restricts `/api/owner/**` to `RESTAURANT_OWNER`, `/api/admin/**` to `ADMIN`, and `/api/cart/**`, `/api/customer/**`, `/api/profile/**`, `/api/checkout/**`, `/api/orders/**` to `CUSTOMER`. `AuthService.registerOwner` assigns `RESTAURANT_OWNER` server-side only (never `ADMIN`). `RestaurantService` verifies `owner_id`, enforces one restaurant per owner, defaults owner submissions to `PENDING`, blocks status toggles while `PENDING`/`REJECTED`/suspended, and resets `REJECTED` submissions to `PENDING` on owner update.
- **Admin Governance & Verification:** Added restaurant approve/reject/suspend endpoints and `AdminUserController` account suspension (blocking self-suspension). Verified via `.\mvnw.cmd clean test` (`128/128` passed on `quickbite_test_db`) and `npm run build` (`137` modules).

## FC-11 to FC-14 — Active Session Revocation, Smoke Tests & Documentation Reconciliation (2026-12-17)
- **Session Revocation on Suspension:** Added `ActiveUserSessionFilter` after `SecurityContextHolderFilter` to verify authenticated DB users on each request and immediately invalidate existing `HttpSession` cookies with HTTP `401` if `is_active = false` or role mismatch occurs.
- **Verification & Doc Reconciliation:** Passed `130/130` backend tests on `quickbite_test_db`, `137`-module Vite build, and live HTTP cookie/CSRF smoke tests on `localhost:8080` + `localhost:5173`. Reconciled `AGENTS.md`, `README.md`, `MASTER-PROMPT.md`, `ARCHITECTURE.md`, `DATABASE-DESIGN.md`, `AUTHENTICATION.md`, `PROGRESS.md`, and `DECISION-LOG.md`.
