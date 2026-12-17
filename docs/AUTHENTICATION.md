# QuickBite — Authentication & Spring Security

<!-- QB-CURRENT-START -->
**Current project checkpoint:** Authentication and React session flows extended in **Foundation Correction (`FC-06`–`FC-12`)** to three roles (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`), `POST /api/auth/register-owner`, active-session revocation (`ActiveUserSessionFilter`), owner isolation (`/api/owner/**`), and admin user/restaurant governance. **Phase 7 next.** This document describes authentication, not production security certification.
<!-- QB-CURRENT-END -->

**Last updated:** 2026-12-17
**Phases:** 4 — Authentication & Spring Security; 5 — React Authentication UI
**Status:** Authentication Phases 4–5 complete. Phase 6 restaurant management also completed and published.
**Next:** Phase 7 — Categories and Food Items (not started).

## 1. Architecture and scope

Java 21, Spring Boot 4.2.0, Spring Security, Spring MVC, Spring Data JPA, Hibernate and MySQL. Authentication is server-side session based, not JWT based. The existing eight-table schema is unchanged. No paid authentication service or new dependency is required.

Request flow: React (implemented in Phase 5) → security filter chain → AuthController → AuthService → repository/MySQL. Login additionally uses AuthenticationManager → DaoAuthenticationProvider → CustomUserDetailsService → UserRepository, with BCrypt credential verification.

## 2. Source files

All paths below are relative to `backend/src/main/java/com/quickbite/`.

| File | Responsibility |
|---|---|
| config/SecurityConfig.java | Encoder, provider, manager, session context, CSRF, CORS and authorization |
| security/CustomUserDetailsService.java | Load database user and map role and active status |
| security/CustomAuthenticationEntryPoint.java | JSON 401 response |
| security/CustomAccessDeniedHandler.java | JSON 403 response |
| service/AuthService.java | Registration, credential authentication, current user lookup |
| controller/AuthController.java | Five authentication endpoints and session lifecycle |
| dto/auth/RegisterRequest.java | Registration validation |
| dto/auth/LoginRequest.java | Login validation |
| exception/GlobalExceptionHandler.java | Existing handler extended for authentication and access denial |
| dto/user/UserResponse.java | Existing password-free response DTO |
| response/ApiResponse.java | Existing standardized response envelope |
| repository/UserRepository.java | Existing email lookup and existence check |
| entity/User.java, entity/Role.java | Existing user model and CUSTOMER/ADMIN roles |

## 3. Registration and credentials

- Public registration assigns `CUSTOMER` (`/api/auth/register`) or `RESTAURANT_OWNER` (`/api/auth/register-owner`) on the server with `active=true`. It never accepts `ADMIN` or a client-supplied role/password hash.
- `ActiveUserSessionFilter` checks authenticated database users on every request and immediately invalidates existing `HttpSession` cookies with HTTP `401` if an account is suspended (`is_active=false`) or its role changes.
- Email is trimmed and lowercased with Locale.ROOT. Duplicate email is checked in the service and constrained by the database unique index. Integrity failures are handled without exposing SQL details.
- Passwords are hashed with BCrypt strength 10. Registration requires 8–72 characters, with an additional maximum of 72 UTF-8 bytes in the service. Login also enforces the byte limit. Passwords are not trimmed.
- Full name: required, maximum 100 characters. Email: required, valid email format, maximum 150 characters. Phone: required, ten-digit Indian mobile number beginning with 6–9. Address: optional at registration, maximum 500 characters; blank becomes null.
- Registration does not automatically log the customer in. Disabled accounts cannot authenticate. Login failures use a generic message rather than revealing whether an account exists.
- Request DTO string representations do not reveal passwords. UserResponse never contains password or passwordHash.
- ADMIN accounts must be provisioned through a controlled process; test-only admin records are not a production provisioning mechanism. No public admin registration or default admin password.

## 4. API contract

Base URL: `http://localhost:8080/api/auth`.

| Method | Path | Access | Success status |
|---|---|---|---|
| GET | /csrf | Public | 200 |
| POST | /register | Public, valid CSRF required | 201 |
| POST | /register-owner | Public, valid CSRF required | 201 |
| POST | /login | Public, valid CSRF required | 200 |
| GET | /me | Authenticated | 200 |
| POST | /logout | Authenticated, valid CSRF required | 200 |

Standard envelope: `success` (boolean), `message` (string), `status` (number), `data` (payload or null).

### GET /csrf

Returns `data.headerName` (X-CSRF-TOKEN), `data.parameterName` (_csrf), and `data.token` (generated token). Response is not cacheable. Keep the session cookie associated with the token.

### POST /register

Content-Type: application/json; include the current CSRF header and session cookie.

```json
{
  "fullName": "Demo Customer",
  "email": "demo@example.com",
  "password": "<example-password>",
  "phone": "9876543210",
  "address": "Pune, Maharashtra"
}
```

Illustrative payload only; do not hardcode real credentials. Success message: Registration successful. Returns UserResponse. Invalid input or duplicate registration returns 400.

### POST /login

```json
{
  "email": "demo@example.com",
  "password": "<example-password>"
}
```

Include current CSRF token and cookie. Success message: Login successful. Returns UserResponse and establishes authenticated session. Invalid credentials return 401. Invalid request fields return 400. Retrieve a fresh CSRF token after login.

### GET /me

Returns current UserResponse with message User retrieved successfully. Unauthenticated requests return 401. UserResponse fields: id, fullName, email, phone, address, role, active.

### POST /logout

No JSON body required. Send current CSRF header and session cookie. Success message: Logout successful; data is null. Session and security context are invalidated. Retrieve a fresh CSRF token before subsequent login or registration.

## 5. Session lifecycle

1. Fetch CSRF token, allowing browser to receive session cookie.
2. Submit login with token and cookie.
3. Authenticate credentials using database-backed provider.
4. Apply ChangeSessionIdAuthenticationStrategy to protect existing sessions against fixation.
5. Clear the previous CSRF token using CsrfAuthenticationStrategy.
6. Explicitly save authenticated SecurityContext using HttpSessionSecurityContextRepository.
7. Fetch a fresh CSRF token and use the authenticated cookie for subsequent requests.
8. Logout clears CSRF token and invokes SecurityContextLogoutHandler to invalidate the session and clear authentication.

SessionCreationPolicy.IF_REQUIRED is used. Form login, HTTP Basic and framework default logout are disabled in favor of the custom REST flow. Do not store session identifiers or passwords in localStorage. Browser manages the session cookie.

## 6. CORS and CSRF

CORS is configured for `/api/**`, with allowed origin `http://localhost:5173`, credentials enabled, methods GET, POST, PUT, PATCH, DELETE, OPTIONS, headers Content-Type, Accept, X-CSRF-TOKEN and preflight max age 3600 seconds. Use localhost consistently, not 127.0.0.1 or an arbitrary frontend port.

CSRF uses HttpSessionCsrfTokenRepository and Spring Security's default token request handling. Send the token returned by the endpoint using its headerName. Do not disable CSRF to fix frontend integration. Missing or invalid CSRF tokens on protected state-changing requests return 403. CORS rejection may use framework-generated non-JSON responses.

## 7. Authorization rules

| Request | Required access |
|---|---|
| GET /api/auth/csrf | Public |
| POST /api/auth/register, /api/auth/register-owner, /api/auth/login | Public + CSRF |
| GET /api/auth/me | Authenticated |
| POST /api/auth/logout | Authenticated + CSRF |
| GET /api/restaurants/**, /api/categories/**, /api/food-items/** | Public |
| /api/owner/** | RESTAURANT_OWNER |
| /api/admin/** | ADMIN |
| /api/cart/**, /api/customer/**, /api/profile/**, /api/checkout/**, /api/orders/** | CUSTOMER |
| Other requests | Denied by default |

Method security is enabled. URL rules for future modules do not mean those controllers or services already exist. Ownership checks and method-level authorization must be implemented and tested in their respective phases. ADMIN does not automatically inherit CUSTOMER access.

## 8. Error handling

- 400: invalid fields, malformed request body, business validation errors.
- 401: Authentication required (security entry point), or Invalid email or password (authentication failure).
- 403: Access denied (authorization or CSRF failure).
- 404: ResourceNotFoundException through existing global handler.

Security filter errors use JSON with success=false, message, status and data=null, and Cache-Control: no-store. MVC validation errors may include field errors in data. Do not expose stack traces or credentials.

## 9. Phase 5 React integration — implemented

React 19, Vite 6, JavaScript, Bootstrap 5, React Router 7 and Axios remain the approved stack. No new dependencies, Redux, TypeScript, JWT or external authentication service were introduced.

### 9.1 Frontend source files

Paths relative to `frontend/src/`:

| File | Responsibility |
|---|---|
| api/axiosClient.js | Credentialed Axios client, JSON headers, 15000 ms timeout |
| api/csrfService.js | In-memory CSRF token cache, request deduplication and generation tracking |
| api/authApi.js | Registration, login, current user and logout API calls |
| context/AuthContext.jsx | User state, session restoration, operation locking and notifications |
| hooks/useAuth.js | Access to authentication context |
| pages/auth/Register.jsx | Registration form and validation |
| pages/auth/Login.jsx | Login form, password visibility and notifications |
| utils/validation.js | Client-side registration and login validation |
| routes/AppRoutes.jsx | Application routes |
| routes/ProtectedRoute.jsx | Authentication and role-aware route guards |
| components/layout/Navbar.jsx | Role-aware navigation and logout |
| components/layout/Footer.jsx | Shared footer |
| components/common/ | Button, InputField, LoadingSpinner and AlertMessage |
| pages/customer/CustomerHome.jsx | Customer authentication verification placeholder |
| pages/admin/AdminHome.jsx | Admin authentication verification placeholder |
| pages/Home.jsx, Unauthorized.jsx, NotFound.jsx | Public and error pages |
| styles/global.css, styles/auth.css | Shared design tokens and responsive authentication styling |
| main.jsx, App.jsx, index.css | Providers, application shell and stylesheet imports |

### 9.2 API client and CSRF lifecycle

- Axios baseURL: `http://localhost:8080/api`; `withCredentials: true`; timeout 15000 ms. Browser manages the session cookie.
- `getCsrfToken` retrieves `/auth/csrf`, validates the response and caches the token and header name in module memory. Concurrent fetches share a pending request; generation tracking prevents stale results from repopulating the cache after clearing.
- `getCsrfHeaders` supplies the token header for registration, login and logout POST requests.
- `clearCsrfToken` invalidates cached and pending token state; `refreshCsrfToken` clears and retrieves a fresh token.
- Successful login and logout trigger a fresh token fetch. If that fetch fails, clear the cache and fetch again before the next write; do not misrepresent the successful authentication operation as failed solely because refresh failed.
- Relevant 403 failures clear cached tokens and show a manual retry message. No automatic replay of rejected or uncertain authentication writes.
- Never persist tokens, passwords or session identifiers in localStorage or sessionStorage. The browser-managed JSESSIONID cookie is not an application-managed token.

### 9.3 Authentication state and forms

- AuthProvider wraps App inside BrowserRouter; useAuth exposes shared state and operations.
- AuthContext tracks user, loading, sessionError, role flags and logoutMessage. Initial GET `/auth/me` restores the session; 401 clears user and cached CSRF state. Other failures display a recoverable session error with Try Again.
- Request-version tracking ignores stale session restoration results. An operation lock prevents overlapping authentication operations within one provider, not across tabs.
- Successful user responses must contain success=true, a positive safe integer ID, string fullName/email, CUSTOMER or ADMIN role and active=true. Registration additionally requires CUSTOMER role.
- Registration collects fullName, email, phone, password, confirmPassword and optional address. Client validates required fields, lengths, email, Indian phone, password minimum eight characters and maximum 72 UTF-8 bytes, matching confirmation and address length. Blank address becomes null. Confirmation is not sent to the API.
- Login validates email and nonblank password with a maximum of 72 UTF-8 bytes. Email is normalized; passwords are never trimmed. Backend validation remains authoritative.
- Registration redirects to login with a success message; no automatic login. Login redirects by role. Forms disable submission while pending and display validation, credential, CSRF and network errors.
- Logout uses POST `/auth/logout`, clears local user state on success (or 401 indicating no authenticated session), and redirects to login. A 403 or uncertain network failure is not reported as successful logout. In-memory logout notification survives route navigation, not a full reload.

### 9.4 Routes and authorization

| Route | Access |
|---|---|
| / | Public |
| /login, /register | Guests; authenticated users redirected by role |
| /customer | CUSTOMER |
| /admin | ADMIN |
| /unauthorized | Public 403 UI |
| * | Not-found UI |

ProtectedRoute checks loading, session verification errors, authentication and allowed roles. Navbar reflects guest, customer or admin state. Spring Security remains authoritative; client guards do not protect backend resources. Customer and admin pages are placeholders, not completed business dashboards.

### 9.5 Error recovery and accessibility

- HTTP 400: display server validation or business errors; 401: invalid credentials or missing session; 403: access/CSRF rejection; network failures: explain uncertain outcomes and allow manual recovery.
- Do not automatically retry non-idempotent requests. Client locking does not guarantee server idempotency.
- Responsive forms, visible keyboard focus, associated labels, aria-invalid and aria-describedby, loading indicators and reduced-motion support were implemented. Formal WCAG and screen-reader audits remain pending.

## 10. Verification evidence

### 10.1 Phase 4 backend baseline

Final command: `.\mvnw.cmd clean test` from backend. Completed 2026-12-15 03:43:12 IST, duration 1m31s, BUILD SUCCESS. 33 production source files, 12 test source files.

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
| Total | 83 |

Failures: 0. Errors: 0. Skipped: 0. Phase 4 added 63 tests. Test counts are not code coverage percentages.

Standalone startup: `.\mvnw.cmd spring-boot:run`, successful at 03:44:31 IST, 21.669 seconds, port 8080, local profile, MySQL 8.0.46, quickbite_db, eight JPA repositories, Hibernate 7.4.15.Final, Tomcat 11.0.27. No generated development security password observed.

Manual browser checks: GET /api/auth/csrf returned success with status 200 and X-CSRF-TOKEN; GET /api/auth/me returned authentication required with status 401. Live token intentionally omitted.

### 10.2 Phase 5 final regression and browser integration

- Backend clean test on 2026-12-16 at 01:05:48 IST: 83 passed, 0 failures, 0 errors, 0 skipped; BUILD SUCCESS in 1m44s; 33 production sources and 12 test sources.
- Standalone backend startup at 01:07:28 IST: 15.453 seconds, port 8080, local profile, eight repositories and MySQL quickbite_db connected.
- Frontend `npm run build`: Vite 6.4.6, 122 modules, 6.33 seconds, successful dist output. No deployment performed.

| Manual acceptance checkpoint | User-confirmed result |
|---|---|
| Customer authentication | 14/14 |
| Admin authentication | 16/16 |
| Database and password security | 15/15 |
| Session, CSRF and authorization | 12/12 |
| Final integration acceptance | 10/10 |

Browser verification covered registration, duplicate email, invalid credentials, customer/admin routing, session restoration after refresh, logout and notification, HttpOnly JSESSIONID, stale CSRF rejection and explicit retry, network recovery and duplicate submission prevention. Responsive checks covered widths 320, 375, 425, 768, 1024 and 1440 pixels. Backend/build evidence was supplied through terminal output; manual checklist results were confirmed by the developer and overlap. They are not independent automated tests.

Five local user records were checked: four CUSTOMER, one ADMIN, all active with 60-character BCrypt-format hashes at cost 10. Format checks alone do not prove password correctness; automated encoder/authentication tests cover matching. A local test account was promoted to ADMIN using a controlled SQL update solely for browser verification. No public admin registration or production provisioning was introduced. Do not record test credentials, personal account details, live cookies or complete hashes in project documentation.

## 11. Issues and resolutions

- Spring Security adds FACTOR_PASSWORD authority during password authentication; test assertions were corrected to include it alongside the role.
- MockMvc session rotation test initially did not simulate the requested session ID; the test request was corrected to model a valid cookie-based session. No production session code change was needed for that correction.
- Manual AuthenticationProvider warning is expected because the custom provider explicitly uses CustomUserDetailsService.
- Mockito dynamic agent warning remains for Phase 14 review. No JTA/LoadTimeWeaver changes required for current local setup.

- Phase 5: logout notification initially failed across navigation; resolved using AuthContext in-memory state.
- Phase 5: stale CSRF recovery, request-version tracking and authentication-operation locking verified within the local browser workflow.
- Phase 5: temporary connectivity interruption resolved by restarting local services; original cause not established.

## 12. Limitations and continuity

Backend technical checks passed within Phase 4 scope and local frontend session/cookie integration was verified in Phase 5. MockMvc is not a real browser; browser checks were manual. Automated frontend tests, malformed response simulation, cross-tab concurrency, server-side idempotency and formal accessibility audits remain pending. Role tests use test-only endpoints and mock principals; future ownership checks are not yet proven. Production HTTPS, cookie policy, session expiry/revocation, brute-force protection, admin provisioning, dedicated test database and broader security review remain to be addressed before production use. Existing sessions may retain previously loaded roles or active status until reauthentication or explicit invalidation. No claim of complete production security.

Preserve the eight tables, 15-phase roadmap, response envelope, repository/security contracts and approved stack. Phase 6 completed and published as `ccaf64b`; Phase 7 is next. The Phase 4–5 verification notes above are historical. No paid tools or silent changes.
