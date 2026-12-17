# QuickBite — Development progress

## Current checkpoint — 2026-12-17
- Phases 1–6 completed (6/15); Foundation Correction **FC-01 through FC-13 completed** (ready for Git commit/push approval and Phase 7 entry).
- Database & schema: `quickbite_db` safely migrated to **10 tables** (`5` users, `4` legacy restaurants `118–121` preserved & backfilled to `APPROVED`); `quickbite_test_db` isolated under Spring `test` profile.
- Security & workflows: 3 roles (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`), `ActiveUserSessionFilter` (immediate HTTP `401` session revocation on suspension), owner registration & onboarding (`/api/auth/register-owner`, `/api/owner/**`), admin approval/rejection/suspension & user governance (`/api/admin/**`), and React UI (`/register-owner`, `/owner`, `/admin/restaurants`, `/admin/users`).
- Verification: `.\mvnw.cmd test` against `quickbite_test_db` -> **130/130 passed** (`0` failures/errors); `npm run build` -> **137 modules** (`18.18s`); live HTTP smoke tests on `localhost:8080` + `localhost:5173` passed. **Interactive browser DOM testing remains pending.**
- Next: Commit/push approval for Foundation Correction, then **Phase 7 — Categories, Food Items & Search**.

## Completed milestones
| Phase | Outcome | Recorded evidence |
|---|---|---|
| 1 | Environment, project setup, DB connectivity | 19/19; 1 test |
| 2 | Schema, entities, enums | 8 tables, 10 FKs, 4 additional unique constraints; 3 tests |
| 3 | Repositories, DTOs, validation, exceptions | 8 repositories, 29 custom queries; 20 tests |
| 4 | Session authentication, BCrypt, roles, CSRF/CORS | 5 auth endpoints; 83 tests |
| 5 | React authentication, protected routes, responsive shell | 16/16; 83 tests; build 122 modules |
| 6 | Public restaurant list/search/detail; admin create/edit/open-close; local images | 17/17; 112 tests; build 135 modules |

Historical evidence: [Phase 1–6 progress archive](archive/PHASE-1-6-PROGRESS.md). Results are recorded historical checks, not rerun during documentation cleanup.

## Future checkpoints
Append at most 15 lines per phase: date, scope, completed work, test/build/manual evidence, limitations, commit/push status, next phase. Update the current checkpoint above. Do not repeat architecture or full source inventory.

### FC-01 to FC-05 Summary (2026-12-17)
- **Scope:** Foundation Correction checkpoints FC-01 (Baseline), FC-02 (DB Audit), FC-03 (Migration Design Approval), FC-04 (Backup, Migration & Test DB Isolation), and FC-05 (10-Entity/Repository & Public Filter Updates).
- **Backup & Migration:** Created timestamped `mysqldump` backup outside Git (`quickbite_db_pre_fc04_20261217_163656.sql`), verified restore (`8` tables, `5` users, `4` restaurants), and executed `V2__fc04_ten_table_upgrade.sql` on `quickbite_db` (updated `schema.sql` for fresh installs).
- **10-Table / 3-Role Foundation:** Added `RESTAURANT_OWNER`, `ApprovalStatus`, `OrderStatus.REJECTED`, `users.pin_code`, `restaurants` ownership/approval/suspension/delivery fee, `cart`/`cart_items`/`orders` `@Version`, `orders` idempotency/snapshots/confirmation, `restaurant_service_areas`, `order_status_history`, and public query exclusions for pending/rejected/suspended restaurants.
- **Verification:** `.\mvnw.cmd clean test` on isolated `quickbite_test_db` (`117/117` passed); `npm run build` (`135` modules). Changes uncommitted locally; **FC-06** next upon approval.

### FC-06 to FC-10 Summary (2026-12-17)
- **Scope:** Three-role Spring Security (`FC-06`), restaurant owner registration (`FC-07`), restaurant onboarding/approval/rejection/suspension & user governance (`FC-08`), owner resource isolation (`FC-09`), and React UI/routing integration (`FC-10`).
- **Backend:** Added `POST /api/auth/register-owner`, `/api/owner/**` (`OwnerRestaurantController`), admin approval/rejection/suspension endpoints (`AdminRestaurantController`), `/api/admin/users/**` (`AdminUserController`/`AdminUserService`), and strict ownership/active-account checks in `RestaurantService` & `AuthService`.
- **Frontend:** Updated `authApi.js`, `restaurantApi.js`, `AuthContext.jsx`, `validation.js`, `Register.jsx` (`/register` + `/register-owner`), `Login.jsx`, `Home.jsx`, `Navbar.jsx`, `AppRoutes.jsx`, `RestaurantCard.jsx`, `RestaurantDetailsPage.jsx`, `AdminRestaurantPage.jsx`, `AdminHome.jsx`; added `OwnerDashboardPage.jsx` and `AdminUsersPage.jsx`.
- **Verification:** `.\mvnw.cmd clean test` on `quickbite_test_db` -> **128/128 passed** (`0` failures/errors); `npm run build` -> **137 modules transformed** in `21.24s`. Changes uncommitted locally; **FC-11** next.

### FC-11 to FC-14 Summary (2026-12-17)
- **Security Hardening (`FC-11`):** Added `ActiveUserSessionFilter` to revoke existing HTTP sessions immediately (`401`) upon user suspension or role mismatch; added regression tests for suspended-session revocation and CSRF enforcement on owner/admin endpoints (`130/130` backend tests passed on `quickbite_test_db`, `137` frontend modules built in `18.18s`).
- **Live Smoke Check:** Verified `localhost:5173` (`200`) and `localhost:8080` (`quickbite_test_db`) end-to-end across customer/owner registration, onboarding (`PENDING` hidden `404`), admin approve (`200`), suspend (`404`), reject, and suspended-session revocation (`401`). **Interactive browser testing remains pending** (Chrome DevTools remote debugging disabled).
- **Docs & Git Readiness (`FC-12`–`FC-14`):** Reconciled `AGENTS.md`, `README.md`, `MASTER-PROMPT.md`, `ARCHITECTURE.md`, `DATABASE-DESIGN.md`, `AUTHENTICATION.md`, `PROGRESS.md`, and `DECISION-LOG.md`. Ready for single Foundation Correction commit/push approval and **Phase 7**.
