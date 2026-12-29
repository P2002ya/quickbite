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

## Phase 7 & 8 + Final Product Excellence Decisions (2026-12-18)
- **Phase 7 & 8 Baselines Published:** Committed and pushed `69d206d` (Phase 7 categories, menus, Smart Meal Finder, PIN serviceability), `e6ea511` (Phase 8 Cart & Intelligent Cart Guardian), and `e8604f0` (optional `local`-only `DevDemoDataSeeder`, disabled by default).
- **14-Table Extension (`V3__fourteen_table_and_ready_status.sql`):** After taking a verified `mysqldump` backup (`quickbite_db_pre_v3_20261218_005612.sql`), safely upgraded `quickbite_db` and `quickbite_test_db` to **14 tables** by adding `favorites`, `reviews` (verified delivered orders only, `1..5` rating), `coupons`, and `coupon_redemptions`, plus `orders` discount/payment snapshot columns (`coupon_code_snapshot`, `discount_amount`, `payment_method`, `payment_status`) and `OrderStatus.READY` (displaying `CONFIRMED` as *Accepted* in UI).
- **Deterministic Smart Food Concierge & Budget Builder:** Hardware audit verified `5.89 GB` total system RAM (`0.59 GB` free while running MySQL + Spring Boot + Vite) and no Ollama binary; approved a deterministic NL parser + Java Budget Combination Engine backed strictly by live MySQL inventory (never fabricating menu items/prices or labelling rule-based parsing as generative AI).
- **Frontend UI & Open-License Dish Imagery:** Added `lucide-react`, upgraded homepage (`Home.jsx`), split visual auth/partner onboarding (`Login.jsx`, `Register.jsx`), floating cart bar (`FloatingCartBar.jsx`), skeleton cards, toast notifications, guest `+ Add` login-resume flow, Cart Guardian same-restaurant dish suggestions & confirmed swap (`/api/cart/suggestions`, `/api/cart/items/{id}/replace`), and dish-specific CC/CC0 photographs under `frontend/public/images/food/` with attributions in [IMAGE-ATTRIBUTIONS.md](IMAGE-ATTRIBUTIONS.md).
- **Deferred Scope:** External email confirmation/password reset remains excluded pending free SMTP configuration; simulated UPI will be clearly labelled alongside COD in Phase 10.

## Phase 8R — Recovery Audit, UX Continuity & Hardware Reassessment (2026-12-21)
- **Exact Image Registry & Attribution Hygiene:** Replaced loose keyword substring image guessing in `foodImages.js` with exact normalized dish-name lookups and neutral [dish-placeholder.svg](../frontend/public/images/food/dish-placeholder.svg); corrected `DevDemoDataSeeder` & [IMAGE-ATTRIBUTIONS.md](IMAGE-ATTRIBUTIONS.md) so dishes without verified photos never show unrelated stock photos, and reset fabricated `4.60` demo rating (`reviews = 0`) to `0.00` (`New`).
- **Safe Guest Cart Intent & Return-Path Guard:** Added `30`-minute expiry, manual Cancel, customer-role guard, and open-redirect validation (`isSafeInternalPath`) across `FoodItemCard`, `Login`, `Register`, and `CartContext`; successful customer registration auto-authenticates and replays pending cart item once via atomic `sessionStorage` consumption while preserving backend price/availability/conflict validation.
- **UI Honesty & Restaurant-Scoped Categories:** Removed premature `"Phase 9/10"` UI text, duplicate `AlertMessage` notifications already covered by `ToastBanner`, added Clear Cart confirmation, and derived `RestaurantDetailsPage` category dropdown options strictly from the active restaurant's menu items.
- **AI Hardware Measurement (`Phase 13C`):** System telemetry measured `6,030 MB` total physical RAM (`649 MB` free) and no Ollama binary; keep a provider-independent AI abstraction for Phase 13C (evaluating zero-cost external API vs lightweight local inference) backed by deterministic Java validation and fallback.
- **Phase 9 Architecture & Marketplace Direction Approved (2026-12-22):**
  - **Table 15 (`customer_addresses`, Phase 9 `V4`):** Add multiple saved addresses with Home/Work labels, ownership checks, and transactional default consistency while preserving `users.address`/`users.pin_code` compatibility and order delivery snapshots.
  - **Table 16 (`password_reset_tokens`, Phase 9 `V4`):** Make email-based Forgot Password mandatory for `CUSTOMER` and `RESTAURANT_OWNER` using hashed CSPRNG single-use tokens (15-min expiry), rate limiting, generic responses, session invalidation after reset, and free SMTP env config (reset tokens never exposed in production logs/responses; isolated local test harness; verified email delivery required).
  - **Opening Hours & Marketplace Dataset (`Phase 13B`):** Keep Phase 9 `V4` strictly scoped to `customer_addresses` and `password_reset_tokens`; defer weekly restaurant opening hours and the coherent Pune-first (plus Mumbai/Bengaluru) 10-kitchen marketplace expansion to `Phase 13B`; preserve legacy IDs `118–121` and resolve demo ownership before Phase 11 order lifecycle testing.
  - **Phase 8R UI Guards:** Hide synthetic/placeholder restaurant phone numbers (`0000000000`, `9876543210`, repeated digits) in [RestaurantDetailsPage.jsx](file:///c:/Users/Dell/eclipse-workspace/QuikeBite/frontend/src/pages/restaurant/RestaurantDetailsPage.jsx) and reserve bottom viewport clearance in `App.jsx` / `global.css` whenever `FloatingCartBar` is active.
- **Contact, Instructions, Location Ordering & Support Scope Update (2026-12-22):**
  - **Phase 9 Cart Serviceability:** Enforce backend cart-level PIN serviceability alongside global location context so Pune customers cannot build/checkout carts from Mumbai-only kitchens; reuse `restaurant_service_areas` without additional tables.
  - **Phase 10 Instructions:** Current `orders` table lacks cooking/delivery instruction columns (`Schema review`: evaluate `cooking_instructions` & `delivery_instructions` snapshots on `orders` before Phase 10, keeping `V4` scoped to `customer_addresses` & `password_reset_tokens` unless combined approval is granted).
  - **Phases 11–12 Support Workflow & Phase 13B Public Contact:** Current schema has no `support_tickets` table; review a minimal DB-backed support workflow (`issue submission -> owner/admin resolution -> customer status`) before Phase 11, never create dummy chat buttons, never expose `users.phone` as public kitchen phone, and display an honest unavailable state when no valid public business contact exists.

## Phase 9A & Final Frozen V7.0 Alignment (2026-12-25)
- **Non-Destructive V4 Migration (`14 -> 16` Tables):** Verified pre-migration backup (`C:\Users\Dell\quickbite_backups\quickbite_db_pre_v4_<timestamp>.sql`) via isolated `quickbite_v4_verify` restore + V4 dry-run before applying [V4__phase9_addresses_and_password_reset.sql](../backend/src/main/resources/db/migration/V4__phase9_addresses_and_password_reset.sql) to `quickbite_db` and `quickbite_test_db` and updating [schema.sql](../backend/src/main/resources/db/schema.sql).
- **Generated Default-Address Marker & Completeness Flag:** `customer_addresses` enforces at most one default address per user via a MySQL `STORED` generated column `default_marker` (`1` vs `NULL`) + `UNIQUE (user_id, default_marker)` and requires `pin_code` whenever `is_delivery_complete = TRUE`. Backfilled `5/5` eligible existing `CUSTOMER` addresses (`1` complete with PIN `411004`, `4` flagged `is_delivery_complete = FALSE` with `NULL` PIN — never fabricating missing PINs).
- **Credential-Timestamp Session Invalidation & Mail Prep:** Added `users.password_updated_at` (`DATETIME(6) NULL`) so Phase 9E can invalidate pre-reset sessions via auth-time timestamp comparison in `ActiveUserSessionFilter`, and added `spring-boot-starter-mail` to `backend/pom.xml` (env-configured SMTP).
- **V7.0 Scope Alignment:** Reconciled `AGENTS.md`, `README.md`, `MASTER-PROMPT.md`, `DEVELOPMENT-ROADMAP.md`, `ARCHITECTURE.md`, `DATABASE-DESIGN.md`, and `PROGRESS.md` with V7.0 Seven Flagship Engineering Systems while keeping the 15-phase roadmap intact.

## Phase 9B — Global Delivery Location & Read-Only Saved Address Discovery (2026-12-27)
- **Authoritative Backend Discovery Reuse:** Reused existing `/api/restaurants/search?pinCode=...`, `/api/food-items/search?pinCode=...`, and `/api/restaurants/{id}/serviceability?pinCode=...` (`ServiceAreaService` + `restaurant_service_areas`) instead of duplicating SQL queries or inventing client-side PIN-to-city mappings.
- **Read-Only `/api/profile/addresses` & Privacy Isolation:** Added customer-scoped `GET /api/profile/addresses` (`SavedAddressResponse`) so guests and customers share one `LocationContext` without persisting private address records to `localStorage` (only manual `{ pinCode, city }` persists; `SAVED_ADDRESS` state and address lists clear immediately on logout or customer account switch; incomplete legacy addresses lacking a 6-digit PIN remain disabled).
- **Cart Preservation Boundary:** Changing location in `LocationContext` preserves existing cart items and displays a compatibility alert on `CartPage.jsx` when the cart's restaurant does not cover the selected PIN; server-side cart PIN mutation blocking remains strictly scoped to Phase 9C.
- **Algorithmic Complexity Clarification (Phase 9A Follow-Up):** MySQL unique/secondary B-tree index lookups on `customer_addresses` and `password_reset_tokens.token_hash` operate in **O(log n)** tree height, while Java SHA-256 token hashing is **O(L)** for token length `L` (not O(1)).

## Phase 9C — Cart Serviceability & Intelligent Conflict Recovery (2026-12-27)
- **Stateless Per-Request Delivery Context Contract:** Rather than silently falling back to `users.pin_code` or mutating persisted user defaults on browse, all cart mutations (`POST /api/cart/items`, `PUT /api/cart/items/{id}`, `POST /api/cart/items/{id}/replace`) and validation endpoints accept explicit `deliveryPinCode` + optional owned `deliveryAddressId`. `CartService` resolves `customer_addresses` ownership (`403 UNAUTHORIZED_SAVED_ADDRESS`), `is_delivery_complete` (`400 INCOMPLETE_SAVED_ADDRESS`), PIN mismatch (`400 SAVED_ADDRESS_PIN_MISMATCH`), and delegates serviceability checks to `ServiceAreaService.findActiveServiceArea`.
- **Conflict Differentiation & Non-Destructive Recovery:** Structured `CartConflictResponse.reasonCode` cleanly separates `RESTAURANT_CONFLICT` (`409` → `CartConflictModal` confirmation) from `LOCATION_NOT_SERVICEABLE` (`409` → preserve existing cart, reject add/increase/invalid replace before clearing items, keep decrease/remove/clear enabled, and offer real serviceable dishes via `GET /api/cart/location-alternatives`).
- **Checkout Revalidation Boundary:** Cart Guardian (`checkoutReady`) evaluates live snapshot state at request time and never substitutes for Phase 10 final transactional checkout revalidation of prices, inventory, kitchen open/active state, and delivery PIN coverage.

## Phase 9D — Customer Profile & Saved Address Management (2026-12-27)
- **User-Locked Transactional Default Switching:** `ProfileService` acquires a pessimistic row write lock via `UserRepository.findByEmailForUpdate` before creating, updating, deleting, or switching default `CustomerAddress` rows, clearing and flushing prior defaults (`clearDefaultForUser`) prior to setting the new `defaultAddress` so concurrent updates never violate MySQL's `(user_id, default_marker)` unique constraint.
- **Address Completeness vs Serviceability:** Any complete saved address (`^[1-9][0-9]{5}$` + mandatory fields) stores `is_delivery_complete = true` regardless of whether open kitchens serve that PIN yet, while incomplete migrated legacy rows retain `is_delivery_complete = false` until edited and cannot become defaults or delivery selections.
- **Synchronized Legacy Compatibility & Location Isolation:** Both `PUT /api/profile` and address mutations funnel `users.address`/`users.pin_code` updates through `syncLegacyUserAddressFields`. Editing or deleting the active `SAVED_ADDRESS` location updates or clears `LocationContext` (triggering `CartContext` revalidation and showing `locationNotice`), while deliberately selected `MANUAL` PINs remain untouched when defaults change.

## Phase 9E — Secure Forgot Password & Cross-Session Invalidation (2026-12-27)
- **Account-Enumeration & Admin-Safety Rules:** `POST /api/auth/forgot-password` returns one uniform `200 OK` payload regardless of email existence, account suspension, `ADMIN` exclusion, or silent per-account (`3` tokens / `15` min) throttling. Only bounded per-IP throttling (`10` requests / `15` min via `request.getRemoteAddr()`, ignoring untrusted forwarded headers) returns `429 Too Many Requests`.
- **Single-Use Token Locking & Trusted Base URL:** `PasswordResetService` locks the `User` row (`findByIdForUpdate`) during both issuance (invalidating earlier unused tokens) and password reset (atomically consuming `usedAt`, invalidating sibling active tokens, and bumping `users.password_updated_at`), and constructs reset links strictly from configured `quickbite.frontend-base-url`.
- **Credential-Timestamp Session Revocation:** `AuthController.login` stores a UTC microsecond authentication timestamp (`QB_AUTH_UTC_ISO`) in the `HttpSession`; `ActiveUserSessionFilter` revokes any session (`401`) whose `QB_AUTH_UTC_ISO` precedes `users.password_updated_at` after reset or password change.
- **Zero-Cost SMTP Isolation:** `quickbite.mail.enabled` defaults to `false` so local development never crashes or transmits real mail without explicit env SMTP credentials (`MAIL_HOST`/`MAIL_USERNAME`/`MAIL_PASSWORD`), while `Phase9EPasswordResetIntegrationTests` verifies `JavaMailSender` invocation via `@MockitoBean`.

## Phase 11A — Central Lifecycle Foundation (2026-12-30)
- **Centralized Transition Policy:** `OrderLifecycleService` owns the permitted matrix, actor permissions, payment eligibility, terminal-state protection, duplicate handling, and atomic status/history persistence. Normal owner progression is `PLACED -> CONFIRMED -> PREPARING -> READY -> OUT_FOR_DELIVERY -> DELIVERED`; owner rejection is only `PLACED -> REJECTED`.
- **Conditional Exception Paths:** Customer cancellation remains deferred to Phase 11E and is returned as a disabled backend action contract. Existing unpaid simulated-payment cancellation/retry semantics remain in `CheckoutService` and are not reopened by 11A.
- **Payment/Kitchen Eligibility:** COD remains kitchen eligible at `PENDING`; SIMULATED_UPI requires `SIMULATED_PAID`. Active kitchen queue statuses are `PLACED`, `CONFIRMED`, `PREPARING`, `READY`, and `OUT_FOR_DELIVERY`; cancelled, rejected, delivered, and unpaid failed orders are excluded.
- **Locking & Contracts:** Owner transitions lock the order by `(order_id, restaurant.owner_id)` with `PESSIMISTIC_WRITE`; customer operations reuse customer-row/order-lock ordering. Owner order list/detail APIs expose state-derived disabled permitted-action contracts for future 11B/11D UI. No schema migration was needed.

## Phase 11C — Intelligent Restaurant Operations (2026-12-30)
- **V6 Persisted Operations Configuration:** Approved V6 added `restaurants.active_order_capacity INT NOT NULL DEFAULT 10` with `CHECK >= 1` and `restaurants.busy_mode BOOLEAN NOT NULL DEFAULT FALSE`. Existing quickbite_db/test_db rows received capacity 10/busy false. Isolated 5-row dry-run verified defaults; backups were created before applying.
- **Capacity Definition:** Active workload counts `CONFIRMED`, `PREPARING`, and `READY`; incoming `PLACED` is excluded. `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`, `REJECTED`, and unpaid failed attempts are excluded.
- **Atomic Acceptance:** Restaurant row lock is acquired before order lock. Capacity uses a current-read pessimistic active-order list, preventing REPEATABLE_READ snapshot staleness. Concurrent acceptances for the last slot allow one success and one failure.
- **Busy Policy:** Busy mode blocks accepting additional PLACED orders only. Existing accepted orders continue through preparation/readiness. Existing PLACED orders remain visible. New checkout requests remain PLACED; busy mode does not silently change checkout/discovery/payment semantics.
- **Paid Demo Rejection:** Successfully paid SIMULATED_UPI rejection remains disabled until approved refund/coupon-cancellation policy exists. COD rejection is enabled. No refund or coupon restoration is invented.
- **Reduced Capacity:** Existing workload may exceed newly reduced capacity; existing accepted orders continue. Acceptance remains blocked until active workload falls below capacity.
