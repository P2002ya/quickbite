# QuickBite — Development progress

## Current checkpoint — 2026-12-22
- Phases 1–8 / 8R completed (8/15); prior published commits on `origin/main`: Foundation Correction (`b6d1dd7`), Phase 7 (`69d206d`), Phase 8 Cart & Guardian (`e6ea511`), and optional local demo seeder (`e8604f0`).
- Phase 8R recovery & blocking fixes verified: curated dish imagery & `dish-placeholder.svg`, zeroed unbacked demo rating (`0.00` -> `New`), Breakfast/Nashta & Chai dishes, guest `+ Add -> Login <-> Register` safe resume, Confirm Password toggle, single `ToastBanner` notifications, Clear Cart confirmation, restaurant-scoped menu categories, hidden synthetic phone `0000000000` (visually verified by developer), and `FloatingCartBar` bottom clearance. Location-based cart/discovery enforcement remains **unresolved and scheduled for Phase 9**.
- Updated requirements reconciled in `MASTER-PROMPT.md`, `DEVELOPMENT-ROADMAP.md`, and `DECISION-LOG.md` covering Phase 9 location-based ordering + `V4` (`customer_addresses` #15, `password_reset_tokens` #16), Phase 10 cooking/delivery instructions, Phases 11–12 order-specific support workflow, and Phase 13B compact restaurant profile / public contact / weekly hours / Pune-first marketplace.
- Verification: `.\mvnw.cmd clean test` against `quickbite_test_db` -> **139/139 passed** (`0` failures/errors/skipped); `npm run build` -> **2361 modules** (`41.94s`). Invalid contact placeholder removal visually verified by developer; automated Chrome DevTools DOM check unavailable (`DevToolsActivePort` missing).
- Next: Present **V4 migration design** (`customer_addresses` & `password_reset_tokens`) and begin **Phase 9 — Global Delivery Location, Cart Serviceability, Profile, Saved Addresses & Password Recovery**.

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
- **Verification:** Added `Phase7CategoryFoodSearchIntegrationTests`; final review tightened inactive-category visibility in `FoodItemService` and suspended-restaurant guards in `ServiceAreaService`. `.\mvnw.cmd clean test` on `quickbite_test_db` -> **133/133 passed** (`0` failures/errors/skipped); `npm run build` -> **144 modules** (`22.70s`). Interactive browser DOM check remains pending (`DevToolsActivePort` disabled); Phase 7 committed and pushed to `origin/main` (`69d206d`).

### Phase 8 Summary — Shopping Cart & Intelligent Cart Guardian (2026-12-17)
- **Backend & Security:** Added `/api/cart/**` (`CartController`, `CartService`, `CartRepository.findDetailedByUserId`, cart DTOs, `CartRestaurantConflictException`, `GlobalExceptionHandler` `409` conflict + optimistic lock `@Version` handling) enforcing customer isolation, `1..20` quantity validation & merging, single-restaurant enforcement, server-side subtotal + delivery fee calculation, and Cart Guardian validation for price shifts, unavailable dishes, inactive categories, and closed/suspended restaurants.
- **Frontend UI:** Added `cartApi.js`, `CartContext.jsx` / `useCart.js`, `CartConflictModal.jsx`, `CartPage.jsx` (`/cart`), `Navbar.jsx` live cart badge, `CustomerHome.jsx` cart summary, and `Add to Cart` actions in `FoodItemCard.jsx` across restaurant menus and Smart Meal Finder.
- **Verification:** Added `Phase8CartIntegrationTests`; `.\mvnw.cmd test` on `quickbite_test_db` -> **136/136 passed** (`0` failures/errors/skipped); `npm run build` -> **149 modules** (`7.80s`). Committed and pushed as `e6ea511` (Phase 8) and `e8604f0` (optional local demo seeder).

### Phase 8 Recovery, V3 14-Table Migration & UI System Upgrade (2026-12-18)
- **Database & Schema:** Backed up `quickbite_db` (`quickbite_db_pre_v3_20261218_005612.sql`) and executed `V3__fourteen_table_and_ready_status.sql` on `quickbite_db` and `quickbite_test_db`, adding `favorites`, `reviews`, `coupons`, `coupon_redemptions`, `OrderStatus.READY`, and `orders` discount/payment snapshot columns (`14` entities & repositories validated by Hibernate).
- **Cart Recovery & Phase 9 Backend Prep:** Added Cart Guardian same-restaurant suggestions & confirmed swap (`/api/cart/suggestions`, `/api/cart/items/{id}/replace`, frontend `CartPage` swap cards) plus `ProfileService`, `ProfileController`, `ChangePasswordRequest`, and `UpdateProfileRequest`.
- **UI & Imagery:** Installed `lucide-react`; upgraded `Home.jsx`, `Login.jsx`, `Register.jsx`, `RestaurantCard.jsx`, `FoodItemCard.jsx`, `FloatingCartBar.jsx`, `SkeletonCard.jsx`, `ToastBanner.jsx`, guest `+ Add` login-resume, and `48` dish-specific CC/CC0 photos (`IMAGE-ATTRIBUTIONS.md`).
- **Pre-Phase-8R Verification:** `.\mvnw.cmd clean test` (`138/138` passed) and `npm run build` (`2361` modules) prior to Phase 8R image/UX fixes.

### Phase 8R Summary — Interrupted Work Recovery & Blocking QA Fixes (2026-12-21)
- **Images & Demo Seeder:** Backed up `quickbite_db` (`quickbite_db_pre_phase8r_20261221_181718.sql`); updated `DevDemoDataSeeder`, `foodImages.js`, `RestaurantCard.jsx`, and [IMAGE-ATTRIBUTIONS.md](IMAGE-ATTRIBUTIONS.md) to replace mismatched food photos, point `Malai Broccoli Tandoor` to neutral [dish-placeholder.svg](../frontend/public/images/food/dish-placeholder.svg), map `Paneer Makhani Pizza`, reset unbacked `4.60` rating on `Deccan Darbar Kitchen` to `0.00` (`New`), organize `12` categories (`Breakfast & Nashta`, `Sides`, `Hot Beverages`), and add Breakfast/Nashta & Chai dishes without overwriting user accounts or legacy `118–121` ownership.
- **Auth & Cart UX Fixes:** Updated `CartContext.jsx`, `FoodItemCard.jsx`, `Login.jsx`, `Register.jsx`, `CartPage.jsx`, `CustomerHome.jsx`, `SmartMealFinderPage.jsx`, and `RestaurantDetailsPage.jsx` to preserve safe internal `returnTo` across `/login <-> /register`, auto-login after customer registration for seamless cart resume (restricted to `CUSTOMER`, 30-min TTL, Cancel action, open-redirect guard), add Confirm Password toggle + length hint, remove duplicate inline cart banners and premature `"Phase 9/10"` strings, add Clear Cart confirmation, and show restaurant-specific menu categories.
- **Verification & Docs:** Added `DevDemoDataSeederTest`; `.\mvnw.cmd clean test` on `quickbite_test_db` -> **139/139 passed** (`0` failures/errors); `npm run build` -> **2361 modules** (`34.63s`); live `:8080` + `:5173` checks confirmed `51/51` image URLs + placeholder returned `200` and CSRF auth/cart/conflict flows succeeded. Reconciled `AGENTS.md`, `MASTER-PROMPT.md`, `DEVELOPMENT-ROADMAP.md`, `PROGRESS.md`, and `DECISION-LOG.md`. Uncommitted locally; Chrome DevTools DOM check remains blocked (`DevToolsActivePort` missing).
