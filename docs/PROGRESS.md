# QuickBite — Development progress

## Current checkpoint — 2026-12-17
- Phases 1–7 completed (7/15); Foundation Correction **FC-01 through FC-14** synchronized to `origin/main` at commit `b6d1dd7`.
- Database & schema: `quickbite_db` safely migrated to **10 tables** (`5` users, `4` legacy restaurants `118–121` preserved & backfilled to `APPROVED`); `quickbite_test_db` isolated under Spring `test` profile.
- Phase 7 completed: global `categories`, owner-isolated & admin `food_items` menu management, public restaurant menus, Smart Meal Finder (`/meals` with keyword, category, vegetarian, budget & PIN filters), and restaurant PIN-code delivery serviceability (`/api/owner/service-areas`, `/api/admin/**`, `/api/restaurants/{id}/serviceability`), with final consistency review fixes applied.
- Verification: `.\mvnw.cmd clean test` against `quickbite_test_db` -> **133/133 passed** (`0` failures/errors/skipped); `npm run build` -> **144 modules** (`22.70s`). **Interactive browser DOM testing remains pending** (Chrome DevTools remote debugging `DevToolsActivePort` disabled).
- Next: Start **Phase 8 — Shopping Cart**.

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
- **Docs & Git Readiness (`FC-12`–`FC-14`):** Reconciled `AGENTS.md`, `README.md`, `MASTER-PROMPT.md`, `ARCHITECTURE.md`, `DATABASE-DESIGN.md`, `AUTHENTICATION.md`, `PROGRESS.md`, and `DECISION-LOG.md`. Foundation Correction committed & pushed to `origin/main` as `b6d1dd7`.

### Phase 7 Summary — Categories, Food Items & Search (2026-12-17)
- **Backend APIs:** Implemented global category management (`/api/categories`, `/api/admin/categories`), owner-isolated menu CRUD & availability (`/api/owner/menu`), admin menu/PIN management (`/api/admin/restaurants/{id}/menu`, `/api/admin/menu/{id}`, `/api/admin/**`), public restaurant menu/serviceability (`/api/restaurants/{id}/menu`, `/{id}/service-areas`, `/{id}/serviceability`, PIN filter on `/search`), and Smart Meal Finder (`/api/food-items/search`, `/api/food-items/{id}`).
- **Frontend UI:** Added Smart Meal Finder (`/meals`), PIN serviceability & menu filtering on restaurant pages, Owner Dashboard tabs (Menu Management & Delivery PIN Codes), Admin Category (`/admin/categories`) & Restaurant Menu (`/admin/restaurants/:id/menu`) pages, local food photography helper (`foodImages.js`), and `Home.jsx`/`Navbar.jsx` links.
- **Verification:** Added `Phase7CategoryFoodSearchIntegrationTests`; final review tightened inactive-category visibility in `FoodItemService` and suspended-restaurant guards in `ServiceAreaService`. `.\mvnw.cmd clean test` on `quickbite_test_db` -> **133/133 passed** (`0` failures/errors/skipped); `npm run build` -> **144 modules** (`22.70s`). Interactive browser DOM check remains pending (`DevToolsActivePort` disabled); Phase 7 committed and pushed to `origin/main`.
