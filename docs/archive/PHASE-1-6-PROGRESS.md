> Historical snapshot only. Old instructions are superseded by AGENTS.md; relative links refer to original file location.

# QuickBite — Development Progress

<!-- QB-CURRENT-START -->
**LIVE CHECKPOINT — 2026-12-17:** **6/15 phases completed**. Phase 6 restaurant features **17/17**; backend **112/112 tests passed**, frontend Vite build **135 modules**. GitHub and local `main` synchronized at **`ccaf64b`**. **Next: Phase 7 — Categories and Food Items (not started).** All older "next phase" instructions within dated Phase 1–5 logs are historical snapshots, not active work orders.
<!-- QB-CURRENT-END -->

**Last Updated:** 2026-12-17
**Current Checkpoint:** Phase 6 — Restaurant Management COMPLETED (17/17)
**Status:** Phase 6 completed and published on GitHub `main` (`ccaf64b`)
**Completed Phases:** 6/15
**Phase 5 Historical Result:** 16/16 steps completed
**Next Phase:** Phase 7 — Categories and Food Items (not started)
**Project Target:** Seven-day Java Full Stack Capstone
**Additional Development Budget:** ₹0

---

## 1. Verified Software & Environment

| Software / Tool | Verified Version / Status | Notes |
|---|---|---|
| Java JDK | 21.0.11 (Eclipse Adoptium Temurin LTS) | Java and javac verified |
| JAVA_HOME | Unset in shell | Maven Wrapper auto-detects Java |
| Maven Wrapper | Apache Maven 3.10.2 (Wrapper 3.3.4) | Verified |
| Node.js | v24.20.0 | Verified |
| npm | 11.19.0 | Verified |
| Git | 2.55.0.windows.3 | Local repository initialized during Phase 1 |
| MySQL Server | 8.0.46 | MySQL80 service, port 3306 |
| Spring Boot | 4.2.0 | Backend framework |
| Hibernate ORM | 7.4.15.Final | JPA implementation |
| Apache Tomcat | 11.0.27 | Embedded backend server |
| React + Vite | Vite 6.4.6 | JavaScript frontend |
| Database | quickbite_db | Eight application tables verified |

---

## 2. Phase 1 — Project Initialization

**Status:** COMPLETED
**Completion:** 19/19 requirements, according to Phase 1 final report.

### Completed Tasks

- [x] Environment verification: Java, javac, Node.js, npm, Git, MySQL and Maven Wrapper.
- [x] Project directory layout: backend, frontend, docs, AGENTS.md, README.md and .gitignore.
- [x] Git initialization and exclusion rules for node_modules, target, dist, IDE files, environment files and credentials.
- [x] Spring Boot 4.2.0 Maven initialization with Java 21.
- [x] Spring WebMVC, Spring Data JPA, Spring Security, Bean Validation, MySQL Driver and Spring Boot Test dependencies.
- [x] Local Spring profile configuration.
- [x] Git-ignored application-local.properties created and verified.
- [x] quickbite_db database created.
- [x] MySQL connectivity verified through HikariCP and Hibernate.
- [x] Backend compilation successful.
- [x] Initial backend test passed: 1 test, 0 failures, 0 errors.
- [x] Backend startup verified on port 8080.
- [x] Default Spring Security HTTP 401 response observed.
- [x] React + Vite JavaScript frontend initialized.
- [x] React Router, Axios and Bootstrap dependencies installed.
- [x] QuickBite welcome screen created.
- [x] Frontend production build successful.
- [x] Frontend development server and browser UI verified.
- [x] Project documentation created.

### Phase 1 Verification Results

| Verification | Result |
|---|---|
| Maven compilation | BUILD SUCCESS |
| Backend tests | 1 passed |
| Backend startup | 10.467 seconds |
| Backend port | 8080 |
| Frontend port | 5173 |
| Frontend build | Successful in 4.47 seconds |
| npm installation | 95 packages added |
| npm vulnerabilities at installation | 0 |
| Frontend HTTP response | 200 |
| Backend default security response | 401 |

---

## 3. Phase 2 — Database Schema & Domain Modeling

**Status:** COMPLETED — Core technical verification passed.

### 3.1 Implementation Tasks

- [x] Recovered and consolidated the approved eight-table architecture.
- [x] Restored the consolidated 15-phase development roadmap.
- [x] Created backend/src/main/resources/db/schema.sql.
- [x] Configured SQL initialization before Hibernate schema validation.
- [x] Configured Hibernate ddl-auto=validate.
- [x] Implemented eight JPA domain entities.
- [x] Implemented Role enum.
- [x] Implemented OrderStatus enum.
- [x] Updated backend tests.
- [x] Created DATABASE-DESIGN.md.
- [x] Updated architecture documentation.
- [x] Updated project master prompt.
- [x] Updated AGENTS.md.
- [x] Updated README.md.
- [x] Updated decision log.
- [x] Verified backend compilation.
- [x] Verified all three backend tests.
- [x] Verified MySQL database connectivity.
- [x] Verified all eight application tables.
- [x] Verified eight primary keys.
- [x] Verified ten foreign-key relationships.
- [x] Verified four additional unique constraints.
- [x] Resolved backend port conflict.
- [x] Verified fresh Spring Boot application startup.
- [x] Recorded Phase 2 verification results in PROGRESS.md.

### 3.2 Implemented Domain Entities

| Entity | Database Table |
|---|---|
| User | users |
| Restaurant | restaurants |
| Category | categories |
| FoodItem | food_items |
| Cart | cart |
| CartItem | cart_items |
| Order | orders |
| OrderItem | order_items |

### 3.3 Implemented Enums

- Role
- OrderStatus

The approved role and order status values are maintained in the domain source code and database
 design documentation.
### 3.4 Database Table Verification

Executed in MySQL Workbench:

```sql
USE quickbite_db;

SHOW TABLES;
```

Verified tables:

1. cart
2. cart_items
3. categories
4. food_items
5. order_items
6. orders
7. restaurants
8. users

**Result:** 8 expected tables, 8 actual tables, 0 missing tables.

### 3.5 Foreign-Key Verification

| Table | Foreign Key | Referenced Table |
|---|---|---|
| cart | restaurant_id | restaurants |
| cart | user_id | users |
| cart_items | cart_id | cart |
| cart_items | food_item_id | food_items |
| food_items | category_id | categories |
| food_items | restaurant_id | restaurants |
| order_items | food_item_id | food_items |
| order_items | order_id | orders |
| orders | restaurant_id | restaurants |
| orders | user_id | users |

**Result:** All 10 expected foreign-key relationships verified through MySQL information_schema.
### 3.6 Primary and Unique Constraint Verification

| Table | Index / Constraint | Columns |
|---|---|---|
| cart | PRIMARY | id |
| cart | uk_cart_user_id | user_id |
| cart_items | PRIMARY | id |
| cart_items | uk_cart_items_cart_food | cart_id, food_item_id |
| categories | PRIMARY | id |
| categories | uk_categories_name | name |
| food_items | PRIMARY | id |
| order_items | PRIMARY | id |
| orders | PRIMARY | id |
| restaurants | PRIMARY | id |
| users | PRIMARY | id |
| users | uk_users_email | email |

**Result:**

- Primary keys: 8/8 verified.
- Foreign keys: 10/10 verified.
- Additional unique constraints: 4/4 verified.
- Total primary and unique indexes: 12 verified.

### 3.7 Backend Test Verification

Command executed manually from backend/:

```powershell
.\mvnw.cmd test
```

Results:

```text
Tests run: 3
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
Total time: 38.525 seconds
```

Verified:

- Java 21 runtime.
- Spring Boot application context.
- Active local profile.
- HikariCP database connectivity.
- Hibernate initialization.
- JPA EntityManagerFactory initialization.
- Successful execution of all three tests.

### 3.8 Spring Boot Startup Verification

Command:

```powershell
.\mvnw.cmd spring-boot:run
```

Final successful startup:

```text
HikariPool-1 - Start completed.
Initialized JPA EntityManagerFactory.
Tomcat started on port 8080 (http).
Started QuickbiteApplication in 14.983 seconds.
```

**Result:** Successful standalone backend startup.

Backend URL: http://localhost:8080/

### 3.9 Issues Encountered and Resolved

#### Issue 1 — Documentation Gap

The Phase 1 documentation did not contain the complete eight-table schema or 15-phase roadmap.

Resolution:

- Restored the eight-table database architecture.
- Consolidated the 15-phase roadmap.
- Recorded architectural decisions in project documentation.
- Selected explicit SQL schema initialization with Hibernate validation.

#### Issue 2 — Antigravity AI Quota Exhausted

Antigravity reached its individual AI usage limit during Phase 2 verification.

Resolution:

- Continued using the existing project and manual terminal commands.
- Executed Maven tests manually.
- Verified MySQL tables and constraints manually.
- Verified Spring Boot startup manually.
- Updated progress documentation manually.

No additional subscription purchased.

#### Issue 3 — Port 8080 Already in Use

An existing QuickBite Java process was occupying port 8080.

Resolution:

- Identified the listening process using netstat.
- Verified the process using tasklist.
- Confirmed the application class using Get-CimInstance.
- Stopped the identified QuickBite process.
- Restarted the backend successfully.

No application port or architecture changes were required.

### 3.10 Known Non-Blocking Warnings (Phase 2 historical record)

- Default Spring Security development password.
- Zero JPA repository interfaces detected.
- Mockito dynamic Java agent warning.
- No JTA platform configured.

These warnings do not prevent the current application from running.

Repositories will be implemented in Phase 3.

Custom authentication and authorization will be implemented in Phase 4.

### 3.11 Verification Limitations

Core Phase 2 technical checks have passed.

The complete source code has not yet been independently audited for every:

- Column data type and nullability rule.
- Check constraint.
- Cascade and deletion rule.
- Entity fetch strategy.
- Business-rule enforcement.
- Documentation-to-code consistency.

These items must be reviewed during subsequent development and the final testing and security review.
Do not claim that all application business workflows are implemented.

---

## 4. Frozen Project Architecture

### Backend

- Java 21
- Spring Boot
- Spring MVC
- Spring Data JPA
- Hibernate
- Spring Security
- REST APIs
- Bean Validation
- MySQL
- Maven Wrapper

### Frontend

- React
- Vite
- JavaScript
- HTML5
- CSS3
- Bootstrap
- Axios
- React Router

### Architecture

```text
React Frontend
      |
REST API / Controller
      |
Service Layer
      |
Repository Layer
      |
JPA / Hibernate
      |
MySQL Database
```

### Database Management

- Database: quickbite_db
- Exactly eight application tables.
- Explicit SQL schema initialization.
- Hibernate ddl-auto=validate.
- No destructive schema generation.
- No additional database tables without approval.

---
## 5. Consolidated 15-Phase Development Roadmap

| Phase | Development Milestone | Status |
|---|---|---|
| 1 | Project Initialization | COMPLETED |
| 2 | Database Schema & Domain Modeling | COMPLETED |
| 3 | Backend Foundation & Repositories | COMPLETED |
| 4 | Authentication & Spring Security | COMPLETED |
| 5 | React Authentication UI | COMPLETED |
| 6 | Restaurant Management | NEXT — Awaiting developer approval |
| 7 | Categories, Food Items & Search | PENDING |
| 8 | Shopping Cart | PENDING |
| 9 | Customer Profile & Delivery Address | PENDING |
| 10 | Checkout & Order Processing | PENDING |
| 11 | Order History & Status Management | PENDING |
| 12 | Admin Dashboard & Management | PENDING |
| 13 | Full Stack Integration & UI Improvements | PENDING |
| 14 | Testing, Validation & Security Review | PENDING |
| 15 | Documentation, GitHub & Final Delivery | PENDING |


---
## 6. Core Application Modules

- [x] Project initialization.
- [x] Database schema and JPA domain modeling.
- [x] Repository layer.
- [x] Backend foundation.
- [x] Initial DTO foundation and validation.
- [x] Global exception handling foundation.
- [x] User registration, login and logout.
- [x] BCrypt password hashing.
- [x] Customer and admin URL-level authorization.
- [x] Session management, CORS and CSRF protection.
- [x] Authentication and authorization error responses.
- [x] React authentication UI and browser session integration.
- [ ] Restaurant browsing.
- [ ] Category management.
- [ ] Food menu browsing.
- [ ] Restaurant and food search.
- [ ] Food availability enforcement.
- [ ] Shopping cart and quantity management.
- [ ] One-restaurant-per-cart business rule.
- [ ] Customer profile and delivery address management.
- [ ] Checkout and transactional order placement.
- [ ] Order history.
- [ ] Order status management.
- [ ] Admin dashboard.
- [ ] Responsive frontend integration.
- [ ] Final testing and security review.
- [ ] GitHub publication and final documentation.



---

## 7. Seven-Day Development Schedule

| Day | Target Phases | Planned Work |
|---|---|---|
| 1 | Phase 1 | Project initialization |
| 2 | Phases 2–3 | Database, entities and repositories |
| 3 | Phases 4–5 | Security and authentication UI |
| 4 | Phases 6–8 | Restaurants, food and cart |
| 5 | Phases 9–11 | Profile, checkout and orders |
| 6 | Phases 12–13 | Admin and full stack integration |
| 7 | Phases 14–15 | Testing, documentation and delivery |

Phase 2 core verification was completed on 2026-12-14, ahead of its planned Day 2 checkpoint.

The seven-day schedule is a development target, not a guaranteed deadline.

---

## 8. Project Continuity Rules

Before starting any new development phase, read:

1. AGENTS.md
2. README.md
3. docs/MASTER-PROMPT.md
4. docs/ARCHITECTURE.md
5. docs/DATABASE-DESIGN.md
6. docs/DEVELOPMENT-ROADMAP.md
7. docs/PROGRESS.md
8. docs/DECISION-LOG.md
9. docs/AUTHENTICATION.md

Mandatory rules:

- Continue the existing QuickBite project.
- Do not restart from scratch.
- Do not regenerate working code unnecessarily.
- Do not change the approved architecture without user approval.
- Do not add paid services or APIs.
- Do not expose or commit database credentials.
- Preserve completed phase records.
- Verify actual implementation before marking tasks completed.
- Update documentation after each phase.
- For documentation revisions, provide the complete existing file for review and return a complete updated replacement; avoid repeated terminal inspection when the file itself is available.
- Record errors, solutions and technical decisions.
- Use manual development when AI coding quotas are exhausted.
- Never assume that a different AI agent remembers previous conversations.

---

## 9. Local Application Startup Commands

### Backend

From the project root:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

URL: http://localhost:8080/

### Frontend

From the project root, in a separate terminal:

```powershell
cd frontend
npm run dev
```

URL: http://localhost:5173/

### Backend Tests

From backend/:

```powershell
.\mvnw.cmd test
```

### Stop Running Servers

Use Ctrl+C in the corresponding terminal.

Do not start duplicate backend instances on port 8080.

---

## 10. Exact Next Development Step

Phases 1–5: COMPLETED.

Phase 5 — React Authentication UI: Implementation, acceptance and local Git checkpoint completed; final closure record prepared (16/16 steps).

**Current action:** Save the final closure documentation, synchronize remaining status records and create a documentation-only local commit. Do not push to GitHub.

**Next Phase:** Phase 6 — Restaurant Management, only after Phase 5 closure and developer approval.

- Read the continuity documents and inspect the existing Restaurant entity, RestaurantRepository and security configuration.
- Preserve the existing eight-table schema, layered architecture, API response contract and session-based authentication.
- Implement restaurant functionality within the approved Phase 6 scope, including public browsing and authorized administration as specified in the roadmap.
- Reuse existing frontend components, Axios configuration and CSRF handling.
- Verify backend and frontend integration before recording completion.
- Do not begin Phase 7 or later modules prematurely.

**Current build blockers:** None reported. Local implementation checkpoint verified; final closure documentation save and commit remain pending. Antigravity quota reset status remains unverified; manual development is available.

**Additional expenditure:** ₹0.

---

## 11. Phase 3 — Backend Foundation & Repositories

**Completion Date:** 2026-12-15
**Status:** COMPLETED
**Implementation Method:** Manual development with AI-assisted guidance
**Additional Cost:** ₹0

### 11.1 Implementation Checklist

- [x] Inspected all eight existing domain entities.
- [x] Implemented eight Spring Data JPA repository interfaces.
- [x] Implemented 29 custom derived repository query methods.
- [x] Verified repository initialization.
- [x] Verified existing application tests.
- [x] Implemented custom runtime exceptions.
- [x] Implemented standardized generic API response.
- [x] Implemented global exception handling.
- [x] Implemented initial user DTOs and Bean Validation.
- [x] Completed repository integration testing.
- [x] Completed DTO and exception handling unit testing.
- [x] Verified standalone Spring Boot startup.
- [x] Prepared Phase 3 documentation updates.

### 11.2 Implemented Repository Layer

| Repository | Custom Methods |
|---|---:|
| UserRepository | 2 |
| RestaurantRepository | 5 |
| CategoryRepository | 3 |
| FoodItemRepository | 6 |
| CartRepository | 2 |
| CartItemRepository | 4 |
| OrderRepository | 6 |
| OrderItemRepository | 1 |
| **Total** | **29** |

All repositories extend JpaRepository with their corresponding entity and Long primary key.

Repository responsibilities include:

- User lookup and email existence verification.
- Restaurant browsing and filtering.
- Category lookup and active category retrieval.
- Food search and availability filtering.
- Customer cart lookup.
- Cart item retrieval and ownership-scoped lookup.
- Order history and status-based retrieval.
- Order item retrieval.

Business rules remain the responsibility of the service layer.

### 11.3 Implemented Backend Foundation

**Custom exceptions:**

- ResourceNotFoundException
- BadRequestException

**Standard API response:**

- ApiResponse<T>
- Generic response data.
- Success indicator.
- Response message.
- HTTP status code.
- Success and error factory methods.

**Global exception handler:**

- Resource not found — HTTP 404.
- Invalid business request — HTTP 400.
- Bean Validation failure — HTTP 400.
- Invalid request body — HTTP 400.
- Request parameter type mismatch — HTTP 400.

Security-specific HTTP 401 and 403 handling will be implemented in Phase 4.

### 11.4 DTO Foundation

Implemented:

- dto/user/UserResponse.java
- dto/user/UpdateProfileRequest.java

UserResponse excludes password and password hash fields.

UpdateProfileRequest includes validation for:

- Required full name.
- Maximum full name length of 100 characters.
- Required Indian mobile number.
- Ten-digit mobile number format beginning with 6–9.
- Required delivery address.
- Maximum address length of 500 characters.

DTOs are organized into feature-specific packages. Additional DTOs will be implemented during their respective development phases.
DTO field-length constraints must be checked against the database schema before profile management is implemented.
### 11.5 Automated Test Files

| Test File | Tests Passed |
|---|---:|
| QuickbiteApplicationTests.java | 3 |
| RepositoryIntegrationTests.java | 8 |
| DtoValidationTests.java | 6 |
| GlobalExceptionHandlerTests.java | 3 |
| **Total** | **20** |

### 11.6 Repository Integration Verification

Verified against the actual local MySQL database:

- All eight repositories are available.
- User persistence and email lookup.
- Category persistence and case-insensitive lookup.
- Restaurant search and filtering.
- Food item persistence and filtering.
- Empty cart creation without a restaurant.
- Customer cart retrieval.
- Cart item persistence and retrieval.
- Cart item ownership-scoped lookup.
- Cart item row counting.
- Order persistence and retrieval.
- Order status-based lookup and counting.
- Delivery address snapshot preservation.
- Food name snapshot preservation.
- Unit price snapshot preservation.
- Order item retrieval.

All 29 custom repository methods were exercised.

Repository integration tests use transactional rollback to avoid retaining test records.

Auto-increment identifiers may still advance during rolled-back tests.

### 11.7 DTO and Exception Verification

Verified:

- Valid profile request acceptance.
- Blank full name rejection.
- Invalid mobile number rejection.
- Blank address rejection.
- Excessive field length rejection.
- UserResponse excludes password-related fields.
- ResourceNotFoundException response.
- BadRequestException response.
- Successful generic API response creation.

### 11.8 Final Maven Test Results

Command executed from backend/:

`.\mvnw.cmd test`

Verified results:

| Metric | Result |
|---|---|
| Test source files | 4 |
| Tests executed | 20 |
| Tests passed | 20 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build status | BUILD SUCCESS |
| Total execution time | 1 minute 9 seconds |
| Verification timestamp | 2026-12-15 01:40:23 IST |

### 11.9 Final Backend Startup Verification

Command:

`.\mvnw.cmd spring-boot:run`

| Component | Verified Result |
|---|---|
| Java | 21.0.11 |
| Spring Boot | 4.2.0 |
| Hibernate ORM | 7.4.15.Final |
| Hibernate Validator | 9.1.6.Final |
| Apache Tomcat | 11.0.27 |
| MySQL | 8.0.46 |
| Database | quickbite_db |
| Active profile | local |
| JPA repositories | 8 |
| Backend port | 8080 |
| Startup duration | 23.07 seconds |
| Startup status | SUCCESS |
| Verification timestamp | 2026-12-15 01:44:48 IST |

HikariCP connected successfully.

JPA EntityManagerFactory initialized successfully.

Tomcat started successfully on port 8080.

### 11.10 Known Warnings and Resolutions (Phase 3 historical record)

**Resolved:**

- Phase 2 observation of zero repository interfaces is no longer applicable.
- Eight JPA repository interfaces are now detected.

**Remaining non-blocking warnings:**

- Default Spring Security development password — address in Phase 4.
- Mockito dynamic Java agent warning — review in Phase 14.
- No JTA platform configured — expected for current local transaction architecture.
- No LoadTimeWeaver configured — no current corrective action required.

### 11.11 Verification Limitations (at Phase 3 completion)

Phase 3 foundation testing is complete within its approved scope.

The following are not yet fully verified or implemented:

- REST controller HTTP integration.
- JSON response serialization.
- Complete exception-handler HTTP integration.
- Authentication and authorization.
- BCrypt password hashing.
- Session management.
- Repository sorting correctness across multiple records.
- Comprehensive negative and edge-case scenarios.
- One-restaurant-per-cart business rule.
- Food availability enforcement at checkout.
- Transactional checkout service.
- Order status transition rules.
- Snapshot immutability enforcement.
- Separate test database isolation.
- Browser-level verification following Phase 3 startup.

These items remain assigned to their respective development phases.

### 11.12 Architecture Preservation

- No database schema changes.
- No additional application tables.
- No new external dependencies.
- No paid tools or APIs.
- No frontend architecture changes.
- No premature authentication implementation.
- No changes to the approved 15-phase roadmap.

### 11.13 Phase 3 Completion Checkpoint

Repository layer: COMPLETED.

Backend foundation: COMPLETED.

Initial DTO foundation: COMPLETED.

Global exception handling foundation: COMPLETED.

Automated testing: 20/20 PASSED.

Backend startup: VERIFIED.

Documentation: Completed before Phase 4 began.

**Next Phase:** Phase 4 — Authentication & Spring Security.

Phase 4 must preserve the existing eight-table architecture, repositories, DTO foundation, API
response format and exception handling.
Do not restart or regenerate the project.


---

## 12. Phase 4 — Authentication & Spring Security

**Technical verification date:** 2026-12-15
**Status:** COMPLETED — Phase 4 documentation checkpoint closed before Phase 5 began.
**Implementation method:** Manual development with AI-assisted guidance.
**Additional cost:** ₹0.

### 12.1 Implementation checklist

- [x] Existing security dependencies, User entity, repository and schema inspected.
- [x] Authentication package structure created.
- [x] Registration and login DTOs with Bean Validation.
- [x] BCrypt password encoder (strength 10).
- [x] Custom UserDetailsService backed by MySQL.
- [x] DaoAuthenticationProvider and AuthenticationManager.
- [x] SecurityFilterChain and explicit security context persistence.
- [x] Restricted CORS and session-backed CSRF protection.
- [x] Authentication service.
- [x] Authentication REST controller.
- [x] Session fixation protection, session persistence and logout.
- [x] CUSTOMER and ADMIN URL-level authorization; deny-by-default rules.
- [x] HTTP 401 and 403 JSON security responses.
- [x] Automated tests, clean build, standalone startup and two browser endpoint checks.
- [x] Save all Phase 4 documentation and confirm completion.

### 12.2 Production source files

Eight new Java files under backend/src/main/java/com/quickbite/:

| File | Responsibility |
|---|---|
| dto/auth/RegisterRequest.java | Registration input validation |
| dto/auth/LoginRequest.java | Login input validation |
| config/SecurityConfig.java | Security beans, filters, CORS, CSRF and access rules |
| security/CustomUserDetailsService.java | Database-backed user lookup and role mapping |
| security/CustomAuthenticationEntryPoint.java | HTTP 401 JSON response |
| security/CustomAccessDeniedHandler.java | HTTP 403 JSON response |
| service/AuthService.java | Registration, credential authentication and current user lookup |
| controller/AuthController.java | Authentication endpoints and session lifecycle |

Existing GlobalExceptionHandler extended for AuthenticationException and AccessDeniedException. Existing UserResponse and ApiResponse reused.

### 12.3 Registration and authentication rules

- Normalize email using trim and lowercase with Locale.ROOT.
- Public registration assigns CUSTOMER and active=true on the server.
- Full name, email, password and Indian mobile number required; address optional at registration.
- Registration password: 8–72 characters, with a separate maximum of 72 UTF-8 bytes enforced in the service.
- Never trim passwords or return passwords/password hashes in UserResponse.
- BCrypt strength 10; duplicate email check plus database unique constraint and integrity exception handling.
- Disabled accounts cannot authenticate through the login provider.
- Registration does not automatically log in the user.
- No public administrator registration or default administrator credentials introduced.
- During Phase 4, admin test accounts were created in transactional tests with hashed passwords. Phase 5 additionally used a controlled local test admin (Section 13.17).

### 12.4 API contract

| Method | Endpoint | Access | Success status |
|---|---|---|---|
| GET | /api/auth/csrf | Public | 200 |
| POST | /api/auth/register | Public + CSRF | 201 |
| POST | /api/auth/login | Public + CSRF | 200 |
| GET | /api/auth/me | Authenticated | 200 |
| POST | /api/auth/logout | Authenticated + CSRF | 200 |

Responses use ApiResponse<T>: success, message, status, data.

CSRF endpoint returns headerName (X-CSRF-TOKEN), parameterName (_csrf) and token. Do not record live tokens in documentation.

Registration fields: fullName, email, password, phone, address (optional).
Login fields: email, password.
UserResponse fields: id, fullName, email, phone, address, role, active.

### 12.5 Session and access rules

- HttpSessionSecurityContextRepository with explicit save and IF_REQUIRED session creation.
- ChangeSessionIdAuthenticationStrategy rotates an existing valid session ID after login.
- CsrfAuthenticationStrategy clears the previous CSRF token after authentication.
- Logout clears CSRF state and invalidates the session using SecurityContextLogoutHandler.
- HttpSessionCsrfTokenRepository; CSRF remains enabled.
- CORS allows http://localhost:5173 with credentials on /api/**.
- Allowed methods: GET, POST, PUT, PATCH, DELETE, OPTIONS.
- Allowed headers: Content-Type, Accept, X-CSRF-TOKEN.
- Public GET routes: /api/restaurants/**, /api/categories/**, /api/food-items/**.
- ADMIN: /api/admin/**.
- CUSTOMER: /api/cart/**, /api/customer/**, /api/profile/**, /api/checkout/**, /api/orders/**.
- All unlisted routes denied by default.
- Method security enabled; business-level ownership and method authorization tests remain future work.
- Form login, HTTP Basic and default logout disabled in favor of REST authentication.
- HTTP 401 for missing authentication or invalid credentials; HTTP 403 for forbidden access and CSRF failures. CORS rejection may use a framework response.

### 12.6 Automated test results

| Test class | Passed |
|---|---:|
| QuickbiteApplicationTests | 3 |
| RepositoryIntegrationTests | 8 |
| DtoValidationTests | 6 |
| GlobalExceptionHandlerTests | 3 |
| PasswordEncoderTests | 5 |
| AuthDtoValidationTests | 9 |
| RegistrationIntegrationTests | 5 |
| AuthenticationIntegrationTests | 8 |
| AuthControllerIntegrationTests | 8 |
| SessionIntegrationTests | 6 |
| RoleAuthorizationTests | 12 |
| SecurityProtectionTests | 10 |
| **Total** | **83** |

Final command: `.\mvnw.cmd clean test` from backend/.

- Production Java source files: 33.
- Test source files: 12.
- Tests: 83 passed, 0 failures, 0 errors, 0 skipped.
- Build: BUILD SUCCESS.
- Final clean test duration: 1 minute 31 seconds.
- Added during Phase 4: 63 tests.

All nine Step 14 checkpoints passed: regression, BCrypt, DTO/registration, database authentication, REST integration, sessions/logout, role authorization, CORS/CSRF/security errors, and final clean build/startup/browser checks.

### 12.7 Standalone startup and browser verification

Command: `.\mvnw.cmd spring-boot:run`.

| Component | Verified result |
|---|---|
| Java | 21.0.11 |
| Spring Boot | 4.2.0 |
| Hibernate | 7.4.15.Final |
| Tomcat | 11.0.27 |
| MySQL | 8.0.46 |
| Database | quickbite_db |
| Profile | local |
| JPA repositories | 8 |
| Port | 8080 |
| Startup duration | 21.669 seconds |
| Startup timestamp | 2026-12-15 03:44:31 IST |
| Startup result | SUCCESS |

HikariCP and JPA initialized successfully. No generated development security password appeared.

Browser checks supplied by the user:

- GET http://localhost:8080/api/auth/csrf: response status field 200, token and expected header/parameter names returned.
- GET http://localhost:8080/api/auth/me without authentication: response status field 401, message Authentication required, data null.

Actual HTTP statuses also verified by automated MockMvc tests. No live token retained in this document.

### 12.8 Issues resolved

- Authentication authority assertions initially failed because Spring Security also supplied FACTOR_PASSWORD. Tests corrected to include the expected factor authority and role.
- Session ID rotation test initially failed because MockMvc did not simulate a valid requested session ID. Corrected request simulation to include requested ID, validity and cookie origin; assertion retained. All six session tests passed afterward. No production security changes were needed for these test corrections.
- Antigravity quota limitation handled by manual development without additional purchases.

### 12.9 Remaining warnings and limitations

- Manual AuthenticationProvider configuration warning is expected: CustomUserDetailsService is explicitly supplied to DaoAuthenticationProvider.
- Mockito dynamic agent warning: review in Phase 14.
- No JTA platform and no LoadTimeWeaver: no current corrective action needed.
- Role tests use simulated principals and test-only endpoints, not completed business controllers.
- React/browser login, session cookie handling and logout were pending at Phase 4 verification; subsequently verified in Phase 5 (Section 13).
- Resource ownership, active-session revocation after account changes, production cookie/TLS settings, rate limiting and broader security hardening remain unverified.
- Separate test database isolation remains pending; transactional tests use the local database.
- Test count is not a code coverage percentage or proof of complete security.

### 12.10 Architecture preservation and completion gate

- Eight application tables and existing schema preserved.
- No new Maven dependencies, JWT, OAuth, paid APIs or external authentication services.
- No frontend architecture changes and no changes to the 15-phase roadmap.
- Technical verification: 83/83 tests passed; standalone startup and two browser endpoint checks passed.
- Historical Phase 4 completion: 15/15 steps; four project phases completed at closure.
- Phase 5 subsequently began and its current status is recorded in Section 13.



---

## 13. Phase 5 — React Authentication UI

**Status:** COMPLETED — Local checkpoint verified; closure documentation prepared.

**Implementation:** 16/16 steps completed within the local acceptance scope; closure documentation save and commit pending.

**Additional expenditure:** ₹0.

### 13.1 Implementation Checklist

- [x] Step 1 — Existing frontend inspection.
- [x] Step 2 — Frontend folder structure.
- [x] Step 3 — QuickBite design system.
- [x] Step 4 — Reusable UI components.
- [x] Step 5 — Axios API client.
- [x] Step 6 — CSRF token management.
- [x] Step 7 — Authentication API service.
- [x] Step 8 — React AuthContext.
- [x] Step 9 — React Router configuration.
- [x] Step 10 — Registration page.
- [x] Step 11 — Login page.
- [x] Step 12 — Protected routes and role restrictions.
- [x] Step 13 — Navbar, logout and session restoration.
- [x] Step 14 — Responsive styling and error handling.
- [x] Step 15 — Full-stack authentication testing.
- [x] Step 16 — Documentation and completion checkpoint (local checkpoint verified; final closure record prepared).

### 13.2 Verified Frontend Technology Stack

| Technology | Installed Version |
|---|---|
| React | 19.3.1 |
| React DOM | 19.3.1 |
| Vite | 6.4.6 |
| Vite React Plugin | 4.7.0 |
| React Router DOM | 7.18.7 |
| Axios | 1.22.0 |
| Bootstrap | 5.3.9 |
| Language | JavaScript ES6+ |
| Node.js | 24.20.0 |
| npm | 11.19.0 |

No additional frontend or backend dependencies were installed during Phase 5.

### 13.3 Implemented Frontend Structure

```text
frontend/
├── src/
│   ├── api/
│   │   ├── axiosClient.js
│   │   ├── csrfService.js
│   │   └── authApi.js
│   ├── assets/
│   ├── components/
│   │   ├── common/
│   │   │   ├── Button.jsx
│   │   │   ├── InputField.jsx
│   │   │   ├── LoadingSpinner.jsx
│   │   │   └── AlertMessage.jsx
│   │   └── layout/
│   │       ├── Navbar.jsx
│   │       └── Footer.jsx
│   ├── context/
│   │   └── AuthContext.jsx
│   ├── hooks/
│   │   └── useAuth.js
│   ├── pages/
│   │   ├── auth/
│   │   │   ├── Login.jsx
│   │   │   └── Register.jsx
│   │   ├── customer/
│   │   │   └── CustomerHome.jsx
│   │   ├── admin/
│   │   │   └── AdminHome.jsx
│   │   ├── Home.jsx
│   │   ├── Unauthorized.jsx
│   │   └── NotFound.jsx
│   ├── routes/
│   │   ├── AppRoutes.jsx
│   │   └── ProtectedRoute.jsx
│   ├── styles/
│   │   ├── global.css
│   │   └── auth.css
│   ├── utils/
│   │   └── validation.js
│   ├── App.jsx
│   ├── main.jsx
│   └── index.css
├── package.json
├── package-lock.json
└── vite.config.js
```

CustomerHome and AdminHome are authentication verification placeholders. Their complete business functionality belongs to later phases.

### 13.4 Design System and Reusable Components

- Orange-based QuickBite brand identity.
- Primary brand color: #F97316.
- Primary button color: #C2410C.
- Shared CSS variables for colors, typography, spacing, borders, shadows and transitions.
- Bootstrap 5 responsive layout.
- Reusable Button, InputField, LoadingSpinner and AlertMessage components.
- Consistent authentication cards and form styling.
- Responsive navbar and footer.
- Flexbox application shell with footer placement.
- Keyboard focus indicators and reduced-motion support.
- Accessible input labels, validation error associations and loading indicators.

### 13.5 Axios and Authentication API Integration

Axios configuration:

- Base URL: http://localhost:8080/api.
- withCredentials: true.
- Request timeout: 15000 milliseconds.
- JSON request and response headers.
- No JWT or browser-stored authentication tokens.

| Method | Endpoint | Successful Status |
|---|---|---|
| GET | /api/auth/csrf | 200 |
| POST | /api/auth/register | 201 |
| POST | /api/auth/login | 200 |
| GET | /api/auth/me | 200 |
| POST | /api/auth/logout | 200 |

Authentication uses the existing backend ApiResponse and password-free UserResponse contracts.

### 13.6 CSRF Token Management

- Fetch CSRF token from GET /api/auth/csrf.
- Store the token in JavaScript module memory.
- Use the header name supplied by the backend.
- Send the X-CSRF-TOKEN header with authentication POST requests.
- Reuse cached tokens where appropriate.
- Deduplicate concurrent token-fetch requests.
- Use generation tracking to reject stale token-fetch results.
- Refresh the token after successful login and logout.
- Clear stale tokens after relevant authentication or CSRF failures.
- Require explicit user retry after rejected writes.
- Do not automatically replay failed authentication POST requests.
- Never persist live CSRF tokens in documentation or browser storage.

### 13.7 React Authentication Context

AuthContext manages:

- Current authenticated user.
- Initial session loading.
- Session verification errors.
- Authentication state.
- CUSTOMER and ADMIN role state.
- Registration.
- Login.
- Logout.
- Session restoration.
- Logout success notifications.

The useAuth hook provides access to the shared authentication context.

Additional safeguards:

- Request-version tracking prevents stale session responses from overwriting newer authentication state.
- Authentication-operation locking prevents overlapping operations within the same provider.
- Authentication responses are checked for expected success status and user data.
- Valid user responses require a positive integer ID, name, email, supported role and active status.
- Session restoration uses GET /api/auth/me.
- An unauthenticated 401 response clears local authentication state.
- Network failures display a recoverable session verification error.

### 13.8 Registration Implementation

Registration fields:

- Full name.
- Email address.
- Indian mobile number.
- Password.
- Confirm password.
- Optional delivery address.

Validation rules:

- Full name required; maximum 100 characters.
- Email required; maximum 150 characters.
- Mobile number must contain 10 digits and start with 6, 7, 8 or 9.
- Password requires at least eight characters.
- Maximum password size is 72 UTF-8 bytes.
- Confirm password must match.
- Address maximum length is 500 characters.

Additional behavior:

- Normalize email before submission.
- Do not trim passwords.
- Display frontend and backend validation errors.
- Prevent repeated submissions while a request is pending.
- Public registration creates CUSTOMER accounts only.
- Successful registration redirects to login.
- Display registration success notification.
- Do not automatically authenticate newly registered users.

Backend validation remains authoritative.

### 13.9 Login and Logout Implementation

Login supports:

- Email and password validation.
- Password visibility toggle.
- Loading indicators.
- Invalid credential messages.
- CSRF failure recovery.
- Network failure messages.
- CUSTOMER redirect to /customer.
- ADMIN redirect to /admin.
- Session restoration after browser refresh.

Logout supports:

- Authenticated POST request with CSRF protection.
- Backend session invalidation.
- Local authentication state cleanup.
- Fresh CSRF token retrieval.
- Redirect to login.
- Logout success notification.
- Removal of authenticated navigation links.

Logout notifications are stored in memory and are not guaranteed to survive a complete browser reload.

### 13.10 Frontend Routes and Authorization

| Route | Access |
|---|---|
| / | Public |
| /login | Guest; authenticated users redirected |
| /register | Guest; authenticated users redirected |
| /customer | CUSTOMER only |
| /admin | ADMIN only |
| /unauthorized | Public error page |
| * | Not-found page |

ProtectedRoute checks session loading, verification errors, authentication and permitted roles.

Unauthorized users are redirected to the appropriate error or login page.

Frontend route protection is a user-interface safeguard. Spring Security remains the authoritative backend authorization mechanism.

### 13.11 Responsive Design and Accessibility

Responsive verification included:

- 320 × 568.
- 375 × 812.
- 425 × 812.
- 768 × 1024.
- 1024 × 768.
- 1440 × 900.

Verified behavior:

- Responsive login and registration cards.
- Mobile navigation toggle.
- No unexpected horizontal overflow at tested sizes.
- Readable validation messages.
- Responsive footer placement.
- Keyboard navigation and visible focus.
- Associated form labels.
- aria-invalid and aria-describedby attributes.
- Accessible loading and error indicators.

Formal WCAG conformance and screen-reader testing remain pending.

### 13.12 Error Handling and Network Recovery

Implemented and verified handling for:

- HTTP 400 validation and registration errors.
- HTTP 401 invalid credentials and unauthenticated sessions.
- HTTP 403 CSRF or authorization rejection.
- Network failures and request timeouts.
- Backend unavailability.
- Session verification retry.
- Loading-state reset.
- Duplicate submission prevention.
- Manual retry following stale CSRF rejection.

Authentication writes are not automatically retried after uncertain network outcomes.

Client-side operation locking does not guarantee cross-tab concurrency protection or server-side idempotency.

### 13.13 Final Backend Regression Testing

Command executed from backend/:

`.\mvnw.cmd clean test`

| Verification | Result |
|---|---|
| Production Java source files | 33 |
| Test source files | 12 |
| Tests executed | 83 |
| Passed | 83 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |
| Build | BUILD SUCCESS |
| Duration | 1 minute 44 seconds |
| Verification timestamp | 2026-12-16 01:05:48 IST |

No new backend production functionality was required during Phase 5.

The test count is not a code coverage percentage.

### 13.14 Final Backend Startup Verification

Command:

`.\mvnw.cmd spring-boot:run`

| Component | Verified Result |
|---|---|
| Java | 21.0.11 |
| Spring Boot | 4.2.0 |
| Hibernate | 7.4.15.Final |
| Tomcat | 11.0.27 |
| MySQL | 8.0.46 |
| Database | quickbite_db |
| Active profile | local |
| JPA repositories | 8 |
| Backend port | 8080 |
| Startup duration | 15.453 seconds |
| Timestamp | 2026-12-16 01:07:28 IST |
| Startup result | SUCCESS |

HikariCP and JPA initialized successfully.

### 13.15 Final Frontend Production Build

Command executed from frontend/:

`npm run build`

| Verification | Result |
|---|---|
| Vite | 6.4.6 |
| Modules transformed | 122 |
| Build duration | 6.33 seconds |
| Build result | SUCCESS |
| Output directory | dist/ |

Generated production assets:

| Asset | Size |
|---|---:|
| index.html | 412 bytes |
| CSS bundle | 237159 bytes |
| JavaScript bundle | 346594 bytes |

Production build generation was verified. Deployment was not performed.

### 13.16 Full-Stack Integration Acceptance

| Verification | Result |
|---|---|
| Backend automated regression | 83/83 passed |
| Backend startup | Successful |
| Frontend production build | Successful |
| Customer authentication | 14/14 passed |
| Admin authentication | 16/16 passed |
| Database and password security | 15/15 passed |
| Session, CSRF and authorization | 12/12 passed |
| Final integration acceptance | 10/10 passed |

Additional frontend verification:

| Checkpoint | Result |
|---|---|
| Layout verification | 12/12 passed |
| Responsive authentication styling | 12/12 passed |
| Accessibility verification | 12/12 passed |
| Authentication regression | 16/16 passed |
| CSRF failure recovery | 12/12 passed |
| Network and duplicate submission protection | 16/16 passed |
| Final responsive and build verification | 14/14 passed |

Backend test and build results were verified through supplied terminal output. Browser checks were confirmed by the developer using manual verification checklists.

Manual checklist counts overlap and must not be represented as independent automated tests.

### 13.17 Database and Password Security

- Eight application tables preserved.
- Eight primary-key constraints.
- Ten foreign-key constraints.
- Four unique constraints.
- Unique email constraint preserved.
- Five existing local user records verified.
- Four CUSTOMER accounts.
- One ADMIN account.
- All five accounts active.
- All five stored password hashes contain 60 characters.
- All five BCrypt format and cost-factor-10 checks passed.
- No complete password hashes displayed during verification.
- No duplicate email records reported.

A local test account was promoted to ADMIN through a controlled SQL update for development verification. Public registration remains CUSTOMER-only.

Production admin provisioning is not implemented.

Personal account information, passwords, live session identifiers and database credentials must not be included in committed documentation.

### 13.18 Issues Encountered and Resolved

- Antigravity free usage quota exhausted; development continued manually without additional purchases.
- Duplicate development requests during React StrictMode were recognized as development behavior.
- Logout notification initially failed to persist through navigation; resolved using in-memory AuthContext state.
- Application layout spacing corrected using a flexbox application shell.
- InputField accessibility improved by preserving help-text and validation-error associations.
- Authentication response validation and operation locking added to AuthContext.
- Stale CSRF rejection and explicit retry behavior verified.
- Temporary backend/frontend connectivity interruption resolved by restarting local services; exact original cause not established.

### 13.19 Remaining Limitations

- Restaurant, food, cart, checkout and order business functionality remains pending.
- Customer and admin dashboards are placeholders.
- Automated frontend test suite is not implemented.
- Formal accessibility audit and screen-reader testing remain pending.
- Malformed API response simulation remains unverified.
- Cross-tab authentication concurrency remains unverified.
- Server-side request idempotency remains unimplemented.
- Dedicated test database remains pending.
- Production HTTPS, secure cookie configuration and deployment origins require review.
- Login rate limiting and active-session revocation require security review.
- Resource ownership authorization must be implemented during relevant business phases.
- Production admin provisioning remains pending.
- Comprehensive credential review remains pending before public publication; the local checkpoint is verified.

Phase 5 acceptance applies to the local authentication implementation, not production readiness.

### 13.20 Architecture Preservation

- Java 21, Spring Boot 4.2.0 and MySQL retained.
- React 19, Vite 6, JavaScript, Bootstrap, React Router and Axios retained.
- Existing layered backend architecture retained.
- Existing eight-table schema retained.
- Existing session-based Spring Security architecture retained.
- No JWT, Redux, TypeScript, Next.js, microservices or Docker introduced.
- No new paid tools, external authentication providers or paid APIs introduced.
- No changes to the approved 15-phase roadmap.
- Additional development expenditure: ₹0.

### 13.21 Historical Phase 5 Completion Checkpoint (2026-12-16)

- Phase 1: COMPLETED.
- Phase 2: COMPLETED.
- Phase 3: COMPLETED.
- Phase 4: COMPLETED.
- Phase 5: COMPLETED — Local acceptance scope.
- Phase 5 steps completed: 16/16 (closure record prepared).
- Full-stack authentication testing: 8/8 substeps completed.
- Overall completed phases: 5/15 (33.33% by phase count, not effort).
- Historical action at Phase 5 handoff (superseded by published Phase 6 commit `ccaf64b`).
- Next development phase: Phase 6 — Restaurant Management.

Earlier phase verification records are retained as historical records. The latest checkpoint in this section takes precedence for current project status.

Documentation updates through Step 16H were included in the local implementation checkpoint. Final status synchronization and documentation-only commit remain pending.

Do not begin Phase 6 until final closure documentation is saved, committed locally and the developer approves continuation.

### 13.22 Local Git Checkpoint — 2026-12-16

| Verification | Result |
|---|---|
| Branch | main |
| Root commit | d1829f5 |
| Files committed | 93 |
| Insertions | 14,269 |
| Working tree immediately after commit | Clean (`git status --short` returned no output) |
| GitHub publication | Not performed |

Commit message: Complete QuickBite foundation and full-stack authentication through Phase 5.

Git exclusions verified for local database configuration, node_modules, dist and target. The database password in application.properties uses an environment variable placeholder. The broader credential scan flagged 23 locations and was only partially reviewed; this is not a comprehensive secret audit. Complete credential review before public publication. Windows LF/CRLF warnings did not prevent the commit.

The clean working tree result applies to the implementation checkpoint, not subsequent documentation edits. Save this replacement, synchronize remaining closure records and verify the documentation-only commit before starting Phase 6 with developer approval. No architecture, schema or roadmap changes are authorized by this closure.

### Phase 6 — Restaurant Management checkpoint (2026-12-17)

Status: COMPLETED - 17 of 17 steps. Backend 112/112 tests, frontend production build and manual UI checks passed.
Publication: Local commit `ccaf64b` was pushed to GitHub `main` after explicit approval; local and remote synchronized.

#### Implemented
- Public restaurant listing, search and details pages.
- ADMIN restaurant listing and management.
- ADMIN restaurant creation and editing using a reusable React form.
- ADMIN restaurant open/close controls.
- Session-based ADMIN authorization and CSRF-protected write requests.
- Five local illustrative restaurant images.
- Cuisine-aware restaurant image selection with fallback.
- Homepage and ADMIN dashboard navigation improvements.
- Responsive public restaurant listing and mobile navigation.

#### Verified
- Restaurant create and edit operations.
- Restaurant updates persisted after browser refresh.
- Restaurant open/close operations and public visibility.
- Desktop and mobile browser navigation.
- Frontend Vite build: 135 modules transformed, successful.
- Backend Maven clean test: 112 tests passed, 0 failures, 0 errors.
- Preliminary Git filename, secret-pattern and whitespace checks.

#### Architecture
- Java 21, Spring Boot 4.2.0, MySQL retained.
- React, Vite, JavaScript and Bootstrap retained.
- Existing eight-table database architecture retained.
- No paid API or image-hosting dependency added.
- Images are illustrative; restaurant-specific image uploads are not implemented.

#### Remaining
- Phase 6 documentation and Git review completed.
- Staged files reviewed for the authorized local checkpoint.
- Do not push to GitHub without explicit approval.
- Phase 7 may begin after this local checkpoint is committed.
