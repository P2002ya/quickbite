> Historical snapshot only. Old instructions are superseded by AGENTS.md; relative links refer to original file location.

# QuickBite — Technical Decision Log

<!-- QB-CURRENT-START -->
**Current checkpoint:** Phase **6 completed**; GitHub `main` at **`ccaf64b`**. **Phase 7 next**. Numbered dated decisions below are historical records; earlier "pending" checkpoints have since been superseded.
<!-- QB-CURRENT-END -->

This document records approved architectural decisions, tool choices, dependency adjustments, and issue resolutions so future sessions maintain full project continuity.
---

## DEC-001: Approved Tech Stack & Free Local Tooling (2026-12-14)
- **Decision:** Use React 19 + Vite 6 (JavaScript ES6+, not TypeScript), Bootstrap 5, React Router 7, Axios on the frontend; Java 21, Spring Boot 4.2.0, Maven Wrapper (`3.10.2`), and MySQL 8.0 on the backend.
- **Cost:** All tools, libraries, frameworks, and registries (Maven Central, npm public registry, MySQL Community Server, Adoptium OpenJDK) are available without additional development expenditure; licensing and usage limits vary by tool.
- **Exclusions preserved:** No TypeScript, Redux, Next.js, Microservices, or Docker.

---

## DEC-002: Spring Boot Parent Version Correction (`4.2.0.RELEASE` -> `4.2.0`) (2026-12-14)

- **Issue:** When generating the project from `start.spring.io`, the metadata API listed `4.2.0.RELEASE` as the option ID, which produced `<version>4.2.0.RELEASE</version>` in `backend/pom.xml`. Running `.\mvnw.cmd test-compile` failed with:                                              `Non-resolvable parent POM ... org.springframework.boot:spring-boot-starter-parent:pom:4.2.0.RELEASE was not found in https://repo.maven.apache.org/maven2`.
- **Diagnosis:** Checked `https://repo.maven.apache.org/maven2/org/springframework/boot/spring-boot-starter-parent/maven-metadata.xml` and verified that Spring Boot artifacts on Maven Central omit the `.RELEASE` suffix (`4.2.0` is `<latest>` and `<release>`).
- **Resolution:** Updated `<parent><version>` in `backend/pom.xml` (and the version reference in `AGENTS.md`) from `4.2.0.RELEASE` to `4.2.0`.
- **Verification Evidence:** Re-ran `.\mvnw.cmd test-compile` in `backend/`, which resolved all dependencies from Maven Central and exited with code `0` (`BUILD SUCCESS` in `18.137 s`, compiling main and test sources under Java 21).
---

## DEC-003: Maven Wrapper vs Global Maven & `JAVA_HOME` (2026-12-14)
- **Decision:** Use the project's Maven Wrapper (`backend/mvnw.cmd`, Wrapper `3.3.4`, officialApache Maven `3.10.2` URL) instead of installing Maven globally.
- **Observation:** `JAVA_HOME` is currently unset in the shell, but `.\mvnw.cmd` automaticallyresolved JDK `21.0.11` from `C:\Program Files\Eclipse Adoptium\jdk-21.0.11.10-hotspot`. No persistent OS environment modifications were needed.
---

## DEC-004: Secure MySQL Configuration via Environment Variables (2026-12-14)
- **Decision:** Configured `backend/src/main/resources/application.properties` using `${DB_URL:...}`, `${DB_USERNAME:}`, and `${DB_PASSWORD:}` with `spring.jpa.hibernate.ddl-auto=${JPA_DDL_AUTO:none}` and `spring.jpa.open-in-view=false`.
- **Security Rule Preserved:** No database passwords or credentials are hardcoded or committedto Git. `.gitignore` excludes `.env*`, `application-local.*`, `node_modules/`, `target/`, and `dist/`.
---

## DEC-005: No Premature Entities, Tables, or Security Bypass (2026-12-14)
- **Observation:** Initial `.\mvnw.cmd test` run failed on `QuickbiteApplicationTests.contextLoads` with `Unable to determine Dialect without JDBC metadata` before `quickbite_db` and local credentials existed.
- **Decision:** Kept Spring Security and Spring Data JPA enabled as designed; did not mock away security, disable DataSource auto-configuration, or invent premature tables/entities.
---

## DEC-006: Local Spring Profile (`local`) & Verified MySQL Connectivity (2026-12-14)
- **Decision:** Added `spring.profiles.active=${SPRING_PROFILES_ACTIVE:local}` to `backend/src/main/resources/application.properties` while preserving `${DB_URL}`, `${DB_USERNAME}`, and `${DB_PASSWORD}` environment variable placeholders, and created `backend/src/main/resources/application-local.properties` for local MySQL credentials.
- **Security Verification:** Ran `git check-ignore -v backend/src/main/resources/application-local.properties` (matched `.gitignore:29:application-local.properties`) and `git status -u` before the developer entered their password.
- **Verification Evidence:** After the user created `quickbite_db` and entered their local MySQL password in `application-local.properties`:
- `.\mvnw.cmd test` passed (`Tests run: 1, Failures: 0, Errors: 0, Skipped: 0`, HikariPool connected to `jdbc:mysql://localhost:3306/quickbite_db?serverTimezone=UTC`, MySQL `8.0.46`, `MySQLDialect`).
- `.\mvnw.cmd spring-boot:run` started Tomcat on port `8080` (`Started QuickbiteApplication in 10.467 seconds`) and responded with HTTP `401` (expected Spring Security default protection).
---

## DEC-007: Approved 8-Table Database Architecture & 15-Phase Roadmap (2026-12-14)
- **Decision:** Restored the Version 1 database architecture with **exactly 8 tables**: `users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, and consolidated the project roadmap into **15 phases** in `docs/DEVELOPMENT-ROADMAP.md`.
- **Mandatory Rules Enforced:**
  - Customer delivery address stored in `users.address` (no separate `delivery_addresses` table).
- Global `categories` table (`id`, unique `name`, `description`, `is_active`), referenced by`food_items.category_id`.
- Singular `cart` table enforcing one active cart per customer (`uk_cart_user_id`) and one restaurant per cart (`restaurant_id`).
- `cart_items` enforces `uk_cart_items_cart_food (cart_id, food_item_id)` to prevent duplicate items in the same cart.
- `orders` preserves `delivery_name`, `delivery_phone`, `delivery_address` snapshots; `order_items` preserves `food_name_snapshot` and `unit_price_snapshot`.
- Monetary fields use SQL `DECIMAL(10,2)` and Java `BigDecimal`. Roles (`CUSTOMER`, `ADMIN`)and order statuses (`PLACED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`) are stored as `STRING`.
---

## DEC-008: Option B Schema Management & Controlled JPA Cascades (2026-12-14)
- **Decision:** Adopted non-destructive `backend/src/main/resources/db/schema.sql` (`CREATE TABLE IF NOT EXISTS`) executed via `spring.sql.init.mode=${SQL_INIT_MODE:always}` prior to Hibernate `spring.jpa.hibernate.ddl-auto=${JPA_DDL_AUTO:validate}` (no Flyway, no `create`/`create-drop`).
- **Relationship Quality:** All `@ManyToOne` / `@OneToOne` associations use `FetchType.LAZY`. `Order -> OrderItem` uses `CascadeType.PERSIST` only and MySQL foreign keys to `orders`/`order_items`/`users`/`restaurants` use `ON DELETE RESTRICT` to prevent accidental deletion of historical order records.
- **Verification Evidence:** `.\mvnw.cmd test` passed (`Tests run: 3, Failures: 0, Errors: 0, Skipped: 0`) confirming exact 8-table MySQL creation, 8-entity Hibernate `validate` pass, and all 14 unique/FK constraints in `INFORMATION_SCHEMA`.
---

## DEC-009: Manual Development After AI Agent Quota Exhaustion (2026-12-15)

- **Issue:** Antigravity AI coding quota was exhausted during Phase 2.
- **Decision:** Continue development manually using the existing IDE, PowerShell, Maven Wrapper, MySQL Workbench and AI-assisted coding guidance.
- **Resolution:** Implemented and tested Phase 3 without depending on autonomous AI coding agents.
- **Rule:** AI usage limits must not prevent continued development.
- **Cost:** ₹0 additional expenditure.

---

## DEC-010: Spring Data JPA Repository Architecture (2026-12-15)

- **Decision:** Implement one JpaRepository interface for each of the eight existing domain entities.
- **Implementation:** Eight repository interfaces with 29 custom derived query methods.

- **Reason:** Reduce repetitive data access code and maintain separation between persistence and business logic.
- **Rules:**
  - Controllers must not directly implement database operations.
  - Business logic belongs in the service layer.
  - Repository methods must use actual entity property names.
  - Customer-specific queries should support ownership-scoped retrieval.
  - Do not introduce unnecessary native SQL queries.
- **Verification:** All eight repositories initialized successfully and all 29 custom methods were exercised through integration tests.
---

## DEC-011: Standardized API Response and Exception Handling (2026-12-15)

- **Decision:** Use a generic Java record named ApiResponse<T> for standardized REST response bodies.
- **Response fields:** success, message, status and data.
- **Custom exceptions:** ResourceNotFoundException and BadRequestException.
- **Exception handling:** Centralized using @RestControllerAdvice and @ExceptionHandler.

- **HTTP mapping:**
  - Resource not found: 404.
  - Invalid business request: 400.
  - Bean Validation failure: 400.
  - Invalid request body: 400.
  - Request parameter type mismatch: 400.
- **Rule:** Do not expose stack traces, credentials or sensitive internal details through API responses.
- **Decision:** Avoid a broad catch-all exception handler at this stage that could incorrectlyoverride framework-generated HTTP statuses.
- **Deferred:** Security-specific 401 and 403 handling in Phase 4.

---

## DEC-012: Feature-Based DTO Organization (2026-12-15)

- **Decision:** Organize DTOs by application feature rather than placing every DTO in one package.
- **Initial package:** com.quickbite.dto.user.
- **Implemented DTOs:** UserResponse and UpdateProfileRequest.
- **Design:** Use Java records for immutable DTO components and Jakarta Bean Validation for request constraints.
- **Security rule:** Never expose password or password hash fields in response DTOs.
- **Validation:** Required full name, Indian mobile number and address, with explicit field-length limits.
- **Limitation:** Verify DTO field-length limits against the database schema before implementing profile updates.
- **Rule:** Introduce additional DTOs only when their respective features are implemented.

---

## DEC-013: Transactional Repository Integration Testing (2026-12-15)

- **Decision:** Use @SpringBootTest and @Transactional to verify repository operations againstthe existing local MySQL database.
- **Reason:** Verify actual JPA mappings, derived queries, database connectivity and persistence behavior.
- **Implementation:** RepositoryIntegrationTests.java.
- **Test isolation:** Transactional rollback prevents normal test records from remaining in the database.
- **Limitation:** Auto-increment values may advance even when test transactions roll back.

- **Deferred improvement:** Review dedicated test database configuration in Phase 14.
- **Verification:** Eight repository integration tests passed.

---

## DEC-014: Cart Row Count Versus Total Quantity (2026-12-15)

- **Decision:** CartItemRepository.countByCart_Id counts distinct cart item rows, not total food quantities.
- **Example:** A single cart item with quantity 2 produces a row count of 1 and total quantityof 2.
- **Rule:** Calculate the total quantity separately when implementing shopping cart summaries and frontend cart badges.
- **Business logic phase:** Phase 8 — Shopping Cart.

---

## DEC-015: Historical Order Snapshot Verification (2026-12-15)

- **Decision:** Preserve historical delivery and food information in the existing order snapshot fields.
- **Verification:** Repository integration testing confirmed that changes to a customer's current address and a food item's current name and price do not automatically alter the previously stored order snapshots.
- **Monetary type:** Continue using BigDecimal.
- **Rule:** Historical order totals must not be recalculated from current menu prices.
- **Limitation:** Full snapshot immutability and transactional checkout enforcement remain pending.
- **Implementation phases:** Phase 10 and Phase 11.

---

## DEC-016: Phase 3 Testing and Backend Startup Checkpoint (2026-12-15)

- **Decision:** Require successful automated tests and standalone backend startup before closing Phase 3.
- **Final Maven results:**
  - Application tests: 3 passed.
  - Repository integration tests: 8 passed.
  - DTO validation tests: 6 passed.
  - Exception handler and API response tests: 3 passed.
  - Total: 20 passed, 0 failures, 0 errors, 0 skipped.
  - BUILD SUCCESS at 01:40:23 IST.
- **Backend startup verification:**
  - Java 21.0.11.
  - Spring Boot 4.2.0.
  - MySQL 8.0.46.
  - Database quickbite_db.
  - Eight JPA repositories.
  - Tomcat port 8080.
  - Startup duration: 23.07 seconds.
  - Successful startup at 01:44:48 IST.
- **Limitations:** Complete HTTP integration, security testing and comprehensive edge-case testing remain pending.
---

## DEC-017: Phase 3 Architecture Freeze and Phase 4 Boundary (2026-12-15)

- **Decision:** Preserve all previously approved architecture decisions.
- **Database:** Exactly eight application tables.
- **Backend:** Java 21, Spring Boot, Spring MVC, Spring Data JPA, Hibernate and MySQL.
- **Frontend:** React, Vite, JavaScript, Bootstrap, Axios and React Router.
- **Security direction:** BCrypt, database-backed authentication, session management and CUSTOMER/ADMIN authorization.
- **Exclusions preserved:** No TypeScript, Redux, Next.js, microservices, Docker or paid services.
- **Phase boundary:** Do not implement restaurant, food, cart or checkout services during Phase 4.
- **Next phase:** Phase 4 — Authentication & Spring Security.
- **Additional expenditure:** ₹0.

---

## Clarifications to Earlier Decisions

- DEC-004 records the original Phase 1 schema configuration. The current approved schema strategy is DEC-008, which uses explicit SQL initialization and Hibernate validation.
- DEC-007 records the one-restaurant-per-cart requirement. Its complete business-rule enforcement is assigned to the Phase 8 service layer, not guaranteed by the database foreign key alone. - Free local tooling remains mandatory. Free availability does not necessarily mean every external service or AI tool is open-source or has unlimited usage.

---

## DEC-018: Session-based authentication architecture (2026-12-15)

- **Decision / record:** Use server-side HTTP sessions and Spring Security. No JWT, OAuth, external identity provider or new tables.


---

## DEC-019: Registration and credential validation (2026-12-15)

- **Decision / record:** Use RegisterRequest and LoginRequest records with Bean Validation. Normalize email with Locale.ROOT; never trim passwords. Registration requires 8–72 characters; enforce a maximum of 72 UTF-8 bytes in the service. Address is optional at registration. Redact credentials in DTO toString.


---

## DEC-020: BCrypt password hashing (2026-12-15)

- **Decision / record:** Use BCryptPasswordEncoder with strength 10. Store only password hashes. Five encoder tests passed.


---

## DEC-021: Database-backed authentication provider (2026-12-15)

- **Decision / record:** CustomUserDetailsService loads users by normalized email, maps roles and rejects disabled accounts. Explicit DaoAuthenticationProvider and ProviderManager use the configured password encoder. The automatic provider configuration warning is expected.


---

## DEC-022: Customer registration and privilege protection (2026-12-15)

- **Decision / record:** AuthService assigns CUSTOMER and active=true server-side. Registration DTO has no role or active field. Check duplicate email and handle database integrity violations. Admin accounts are provisioned only through controlled mechanisms; test admins are created in transactional tests. No default production admin credentials.


---

## DEC-023: Authentication REST API contract (2026-12-15)

- **Decision / record:** GET /api/auth/csrf (200), POST /api/auth/register (201), POST /api/auth/login (200), GET /api/auth/me (200), POST /api/auth/logout (200). Registration and login are public but require CSRF; me and logout require authentication. Responses use ApiResponse<T> and password-free UserResponse.


---

## DEC-024: Session persistence and fixation protection (2026-12-15)

- **Decision / record:** Use HttpSessionSecurityContextRepository with explicit save and IF_REQUIRED session policy. On login rotate existing session ID, refresh CSRF lifecycle, and save authenticated SecurityContext. Logout clears context, invalidates session and removes CSRF token. Fetch fresh CSRF token after login and logout.


---

## DEC-025: CSRF protection and token lifecycle (2026-12-15)

- **Decision / record:** Use HttpSessionCsrfTokenRepository with X-CSRF-TOKEN header and default token masking. GET /api/auth/csrf returns headerName, parameterName and token with no-store. Missing or invalid tokens on protected writes return 403. Never disable CSRF for frontend convenience.


---

## DEC-026: Restricted CORS configuration (2026-12-15)

- **Decision / record:** Allow only http://localhost:5173 for /api/** during local development. Allow GET, POST, PUT, PATCH, DELETE, OPTIONS and Content-Type, Accept, X-CSRF-TOKEN headers; credentials enabled; max age 3600 seconds. React Axios must use withCredentials: true. Production origins require explicit review.


---

## DEC-027: Role-based access control (2026-12-15)

- **Decision / record:** Public GET restaurant/category/food-item routes; /api/admin/** requires ADMIN; cart/customer/profile/checkout/orders routes require CUSTOMER. Unlisted requests denied by default. Method security enabled. Ownership and service-level business authorization remain for feature phases.


---

## DEC-028: Standardized security error responses (2026-12-15)

- **Decision / record:** CustomAuthenticationEntryPoint returns JSON 401; CustomAccessDeniedHandler returns JSON 403; GlobalExceptionHandler maps authentication and access-denied exceptions. Do not expose credentials or stack traces. Framework CORS rejection may not use the JSON envelope.


---

## DEC-029: Spring Security authority test correction (2026-12-15)

- **Decision / record:** Spring Security adds FACTOR_PASSWORD to password-authenticated principals. Updated test assertions to expect the role and FACTOR_PASSWORD; no production authorization change.


---

## DEC-030: MockMvc session fixation test correction (2026-12-15)

- **Decision / record:** MockMvc initially did not model a valid requested session ID. Set requested session ID, validity and cookie origin in the test request; session rotation test passed. No production change.


---

## DEC-031: Final Phase 4 verification results (2026-12-15)

- **Decision / record:** Final clean test: 83 passed, 0 failures, 0 errors, 0 skipped; 33 production Java files and 12 test files. Standalone startup on port 8080 in 21.669 seconds at 03:44:31 IST on 2026-12-15; eight repositories and MySQL quickbite_db connected. Browser CSRF endpoint returned 200 and unauthenticated me returned 401. No live tokens recorded. Test count is not code coverage. Actual React integration, ownership checks, dedicated test database and production hardening remain pending.


---

## DEC-032: Architecture preservation and Phase 5 boundary (2026-12-15)

- **Decision / record:** Preserve eight tables, existing dependencies, Java 21/Spring Boot/MySQL and React/Vite JavaScript stack, and 15-phase roadmap. Additional expenditure ₹0. Phase 4 technical verification complete; documentation checkpoint was pending at this historical checkpoint. Phase 4 is now closed. Phase 5 implements React authentication UI using existing endpoints, credentials and CSRF lifecycle. Do not start later business modules or change architecture without approval.

---

## DEC-033: Frontend structure and dependency freeze (2026-12-16)

- **Decision / record:** Organize React source by api, components, context, hooks, pages, routes, styles and utils. Retain React 19, Vite 6, JavaScript, Bootstrap 5, React Router and Axios. No new dependencies during Phase 5.


---

## DEC-034: Shared design system and reusable components (2026-12-16)

- **Decision / record:** Use orange brand #F97316 and primary button #C2410C, shared CSS variables, Bootstrap responsive layout, Button, InputField, LoadingSpinner and AlertMessage. Preserve reusable components for later business features.


---

## DEC-035: Credentialed Axios client (2026-12-16)

- **Decision / record:** Use http://localhost:8080/api, withCredentials=true, 15000 ms timeout and JSON headers. Retain the five existing authentication endpoints and ApiResponse/UserResponse contracts. No JWT or browser storage of authentication tokens.


---

## DEC-036: In-memory CSRF lifecycle (2026-12-16)

- **Decision / record:** Cache CSRF token and server-supplied header in module memory; deduplicate concurrent fetches and use generation tracking to reject stale results. Refresh after login/logout; clear on relevant failures. Never automatically replay rejected writes; require explicit retry.


---

## DEC-037: React authentication context (2026-12-16)

- **Decision / record:** Use AuthContext and useAuth for user, loading, session error, role and authentication operations. Restore via GET /api/auth/me. Request-version tracking and operation locking protect against stale responses and overlapping operations within one provider. Validate successful user responses for positive safe integer ID, name, email, supported role and active status.


---

## DEC-038: Registration and login forms (2026-12-16)

- **Decision / record:** Validate required fields, email, Indian mobile number, registration password minimum eight characters and maximum 72 UTF-8 bytes, matching confirmation and optional address. Normalize email, never trim passwords. Backend validation is authoritative. Registration redirects to login without automatic authentication; login redirects according to role.


---

## DEC-039: Role-aware routing and navigation (2026-12-16)

- **Decision / record:** Public home, guest login/register, CUSTOMER /customer, ADMIN /admin, unauthorized and not-found routes. ProtectedRoute handles loading, session errors, unauthenticated users and role mismatch. Navbar reflects role and session. Backend Spring Security remains authoritative. Customer and admin dashboards are placeholders.


---

## DEC-040: Logout notification and session restoration (2026-12-16)

- **Decision / record:** Use in-memory AuthContext logoutMessage to preserve notification across navigation; it need not survive full reload. Successful logout clears local user and refreshes CSRF; 401 on logout is treated as already unauthenticated. Network uncertainty must not be presented as confirmed logout.


---

## DEC-041: Responsive application shell and accessibility (2026-12-16)

- **Decision / record:** Use flexbox application shell and shared auth.css; preserve mobile navigation and footer placement. InputField combines existing aria-describedby with validation error ID. Manual keyboard and responsive checks passed; formal WCAG and screen-reader audit pending.


---

## DEC-042: Error recovery and duplicate submission protection (2026-12-16)

- **Decision / record:** Handle 400 validation, 401 credentials/session, 403 CSRF/access rejection, and network uncertainty. Clear stale CSRF and allow explicit retry. Disable pending form submissions and guard operations. Cross-tab concurrency and server idempotency are not established.


---

## DEC-043: Controlled local administrator verification (2026-12-16)

- **Decision / record:** Public registration remains CUSTOMER-only. A dedicated local test account was promoted to ADMIN through a narrowly scoped SQL update for browser verification. No default production admin credentials or public admin registration. Production provisioning remains pending; do not commit account details.


---

## DEC-044: Phase 5 final integration evidence (2026-12-16)

- **Decision / record:** On 2026-12-16 clean backend test: 83 passed, zero failures/errors/skips, BUILD SUCCESS in 1m44s. Backend startup 15.453s, port 8080, eight repositories and MySQL connected. Vite build 122 modules in 6.33s. User-confirmed manual customer/admin, session, CSRF, responsive and network checks passed. Five local accounts: four CUSTOMER, one ADMIN; BCrypt format/cost checks passed. Manual checks are not automated tests or coverage; no deployment performed.


---

## DEC-045: Documentation continuity and complete-file workflow (2026-12-16)

- **Decision / record:** Preserve historical decisions and approved roadmap. Review complete uploaded documentation files and return complete replacements rather than repeatedly requesting partial terminal output. Use terminal checks only when necessary, particularly Git exclusions and local commit verification. Never include personal account details, credentials, hashes or live tokens.


---

## DEC-046: Phase 5 completion boundary and pending Git checkpoint (2026-12-16)

- **Decision / record:** Phases 1–4 complete; Phase 5 technical implementation and testing complete (15/16 steps). Documentation, credential exclusion review and local Git checkpoint remain pending. Preserve eight tables, existing stack and 15 phases; additional expenditure ₹0. Phase 6 Restaurant Management starts only after final freeze and developer approval. No GitHub push without approval. Production hardening, dedicated test DB, automated frontend tests and business ownership checks remain pending.

---

## DEC-047: Local Git checkpoint and limited credential verification (2026-12-16)

- **Verification:** Git exclusions for application-local.properties, node_modules, dist and target passed. File inventory was reviewed; an unnecessary empty file was removed. The main application.properties database password uses an environment variable placeholder.
- **Limitation:** The preliminary credential scan flagged 23 locations; the broader content review was not completed. This is not a comprehensive secret audit. Complete the review before public publication.
- **Checkpoint:** First local root commit `d1829f5` on branch `main`, message: Complete QuickBite foundation and full-stack authentication through Phase 5. Git reported 93 files changed and 14,269 insertions. Subsequent `git status --short` returned no output.
- **Publication:** No GitHub push performed. Windows LF/CRLF warnings did not prevent the commit.

---

## DEC-048: Phase 5 local acceptance and Phase 6 handoff (2026-12-16)

- **Decision / record:** Phase 5 technical acceptance and initial local Git checkpoint are complete. This supersedes the pending checkpoint status in DEC-046. Phase 5 is accepted within its local development scope; final documentation synchronization and documentation-only commit remain pending.
- **Evidence:** 83 backend tests passed with zero failures, errors or skips; backend startup, frontend production build and developer-confirmed browser integration checks passed.
- **Continuity:** Preserve the eight-table schema, approved technology stack, session-based security, API response contract and 15-phase roadmap. No new dependencies or additional expenditure.
- **Next phase:** Phase 6 — Restaurant Management, after documentation closure and explicit developer approval. Inspect the existing Restaurant entity, repository and security configuration before implementation.
- **Limitations:** Production hardening, comprehensive credential review, dedicated test database, automated frontend tests and business ownership checks remain pending. Do not publish to GitHub without approval.

### Phase 6 - Restaurant Management Decisions

Date: 2026-12-17

1. Preserve the existing eight-table MySQL database schema.
2. Use existing Restaurant entity and Spring Data JPA repository.
3. Keep Controller -> Service -> Repository architecture.
4. Public users may browse available restaurants.
5. ADMIN users may create, edit, open and close restaurants.
6. Keep session-based Spring Security and CSRF protection.
7. Use reusable React components for restaurant forms and cards.
8. Store illustrative restaurant images locally in React assets.
9. Use consistent name/cuisine-based image selection with fallback.
10. Do not introduce paid APIs or external image dependencies.
11. Restaurant-specific image uploads are outside Phase 6 scope.
12. Preserve the approved React, Spring Boot, MySQL technology stack.
13. Complete testing, documentation and Git review before Phase 7.

Implementation status: Phase 6 completed (17/17). Local commit `ccaf64b` created; GitHub `main` push subsequently approved and completed (2026-12-17).
