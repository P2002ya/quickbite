# 04 — Functional Sequence Diagrams (Implemented Flows)

These diagrams document all **implemented functional flows** of the Phase 6 baseline, including UI navigation, authentication and restaurant operations. Each diagram is mapped to a code entry point. **Do not infer working cart, food menu, checkout or order flows from their modeled entities; no such controllers/services exist at commit `ccaf64b`.**

## F01 — Application startup and session restore

`main.jsx` mounts `AuthProvider`; it calls `getCurrentUser` on startup. A 401 creates guest state; other verification problems can show a retry state.

```mermaid
sequenceDiagram
    autonumber
    actor Visitor
    participant React as React / AuthProvider
    participant AuthAPI as authApi.getCurrentUser
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant Repo as UserRepository
    Visitor->>React: Load QuickBite SPA
    React->>AuthAPI: restoreSession()
    AuthAPI->>Ctrl: GET /api/auth/me with session cookie
    alt Valid authenticated session
      Ctrl->>Svc: getCurrentUser(authentication.name)
      Svc->>Repo: findByEmail(normalized email)
      Repo-->>Svc: User
      Svc-->>Ctrl: UserResponse
      Ctrl-->>React: 200 user payload
      React->>React: setUser and role-aware navigation
    else Unauthenticated
      Ctrl-->>React: 401
      React->>React: setUser(null); guest navigation
    else Other error
      Ctrl-->>React: error
      React->>React: show sessionError / Try Again
    end
```

## F02 — CSRF token acquisition for a write

`csrfService.js` caches token and an in-flight token promise; its generation counter discards stale requests.

```mermaid
sequenceDiagram
    autonumber
    participant UI as React caller
    participant CSRF as csrfService
    participant AX as axiosClient
    participant Ctrl as AuthController.csrf
    participant Session as HttpSessionCsrfTokenRepository
    UI->>CSRF: getCsrfHeaders()
    alt Cached token is present
      CSRF-->>UI: X-CSRF-TOKEN header
    else Token absent
      CSRF->>AX: GET /auth/csrf
      AX->>Ctrl: GET /api/auth/csrf with credentials
      Ctrl->>Session: obtain session token
      Session-->>Ctrl: token/headerName
      Ctrl-->>CSRF: token response
      CSRF->>CSRF: validate header and cache token
      CSRF-->>UI: X-CSRF-TOKEN header
    end
```

## F03 — New customer registration

`Register.jsx → AuthContext.register → authApi.registerUser → AuthController.register → AuthService.register → UserRepository`. Registration creates `CUSTOMER`, never `ADMIN`.

```mermaid
sequenceDiagram
    autonumber
    actor Guest
    participant Form as Register.jsx
    participant Context as AuthContext
    participant API as authApi / csrfService
    participant Security as CSRF filter
    participant Ctrl as AuthController
    participant Svc as AuthService
    participant Repo as UserRepository
    participant DB as MySQL users
    Guest->>Form: Enter registration data
    Form->>Form: Client input validation
    Form->>Context: register(data)
    Context->>API: registerUser(data)
    API->>Security: POST /api/auth/register + CSRF
    Security->>Ctrl: allow public route
    Ctrl->>Svc: register(@Valid RegisterRequest)
    Svc->>Repo: existsByEmail(normalized email)
    alt New email and valid password
      Svc->>Svc: BCrypt encode; role=CUSTOMER; active=true
      Svc->>Repo: saveAndFlush(User)
      Repo->>DB: INSERT users
      DB-->>Repo: inserted user
      Repo-->>Svc: User
      Svc-->>Ctrl: UserResponse (no password)
      Ctrl-->>Form: 201 registration successful
      Form-->>Guest: success and login navigation
    else Invalid/duplicate
      Svc-->>Ctrl: BadRequestException
      Ctrl-->>Form: 400 validation/error response
    end
```

## F04 — Login and session establishment

After authentication, the controller changes session ID, applies `CsrfAuthenticationStrategy`, explicitly stores the security context, and the frontend refreshes the token. This is session-based authentication, not JWT.

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Page as Login.jsx / AuthContext
    participant API as authApi.loginUser
    participant Filter as Spring Security
    participant Ctrl as AuthController.login
    participant Svc as AuthService
    participant Provider as AuthenticationManager / BCrypt
    participant Details as CustomUserDetailsService
    participant Repo as UserRepository
    participant Session as HTTP session/security context
    User->>Page: Submit credentials
    Page->>API: loginUser(email,password)
    API->>Filter: POST /api/auth/login + CSRF
    Filter->>Ctrl: permitted route
    Ctrl->>Svc: authenticate(LoginRequest)
    Svc->>Provider: authenticate(token)
    Provider->>Details: loadUserByUsername(email)
    Details->>Repo: findByEmail(email)
    Repo-->>Details: User + role + active status
    Details-->>Provider: UserDetails
    Provider->>Provider: check password hash and status
    alt Valid credentials
      Provider-->>Svc: Authentication
      Svc-->>Ctrl: Authentication
      Ctrl->>Session: change session ID, rotate CSRF, save security context
      Ctrl-->>API: 200 UserResponse
      API->>API: refresh CSRF token
      API-->>Page: user including role
      Page-->>User: navigate /admin or /customer
    else Invalid or disabled
      Provider-->>Ctrl: authentication failure
      Ctrl-->>Page: 401
    end
```

## F05 — Role-based React navigation and backend authorization

The React guard improves UX; only Spring Security provides an enforceable authorization boundary.

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Router as AppRoutes / ProtectedRoute
    participant Context as AuthContext
    participant Page as ADMIN page
    participant Backend as SecurityFilterChain
    User->>Router: Navigate /admin/restaurants
    Router->>Context: read user, loading, role
    alt Session unknown or unauthenticated
      Router-->>User: loading/retry or redirect /login
    else Role is not ADMIN
      Router-->>User: redirect /unauthorized
    else Role is ADMIN
      Router->>Page: render AdminRestaurantPage
      Page->>Backend: GET /api/admin/restaurants + session
      alt Server has ROLE_ADMIN
        Backend-->>Page: 200 data
      else Server rejects authorization
        Backend-->>Page: 401/403 (regardless of React role)
      end
    end
```

## F06 — Logout

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Nav as Navbar / AuthContext
    participant API as authApi.logoutUser
    participant Ctrl as AuthController.logout
    participant Session as CSRF token + session security context
    User->>Nav: Click Logout
    Nav->>API: logoutUser()
    API->>API: getCsrfHeaders()
    API->>Ctrl: POST /api/auth/logout + cookie + CSRF
    Ctrl->>Session: saveToken(null)
    Ctrl->>Session: logout; invalidate session
    Ctrl-->>API: 200
    API->>API: refresh CSRF token
    API-->>Nav: success
    Nav->>Nav: clear user; show confirmation/navigation
```

## F07 — Public open-restaurant listing

`RestaurantListPage` gets only open restaurants, sorted by rating descending in the repository. React displays cards and count.

```mermaid
sequenceDiagram
    autonumber
    actor Visitor
    participant Page as RestaurantListPage
    participant API as restaurantApi
    participant Ctrl as RestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant DB as MySQL restaurants
    Visitor->>Page: Open /restaurants
    Page->>API: getOpenRestaurants()
    API->>Ctrl: GET /api/restaurants
    Ctrl->>Svc: getOpenRestaurants()
    Svc->>Repo: findByOpenTrueOrderByRatingDesc()
    Repo->>DB: SELECT open restaurants
    DB-->>Repo: Restaurant rows
    Repo-->>Svc: entities
    Svc-->>Ctrl: RestaurantResponse list
    Ctrl-->>Page: 200 ApiResponse
    Page-->>Visitor: count, restaurant cards, images
```

## F08 — Public restaurant search and clear filters

Name is partial case-insensitive; city and cuisine are exact case-insensitive. Filters are optional, and queries exclude closed restaurants.

```mermaid
sequenceDiagram
    autonumber
    actor Visitor
    participant Page as RestaurantListPage
    participant API as restaurantApi.searchRestaurants
    participant Ctrl as RestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    Visitor->>Page: Enter name/city/cuisine and Search
    Page->>Page: apply trimmed filters
    Page->>API: searchRestaurants(filters)
    API->>Ctrl: GET /api/restaurants/search?...optional filters
    Ctrl->>Svc: searchRestaurants(name,city,cuisineType)
    Svc->>Svc: normalize blank -> null
    alt All filters absent
      Svc->>Repo: findByOpenTrueOrderByRatingDesc()
    else At least one filter present
      Svc->>Repo: searchOpenRestaurants(...)
    end
    Repo-->>Svc: matching open entities
    Svc-->>Ctrl: response DTOs
    Ctrl-->>Page: 200 results
    Page-->>Visitor: filtered cards or empty state
    Visitor->>Page: Clear filters
    Page->>Page: reset and reload open listing
```

## F09 — Public restaurant details and error cases

**Observed limitation:** shared service lookup does not check open state. A known ID for a closed restaurant may still return details.

```mermaid
sequenceDiagram
    autonumber
    actor Visitor
    participant Page as RestaurantDetailsPage
    participant API as restaurantApi.getRestaurantById
    participant Ctrl as RestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    Visitor->>Page: Open /restaurants/:id
    Page->>Page: check positive safe integer ID
    alt Bad ID
      Page-->>Visitor: invalid ID error
    else Valid ID
      Page->>API: getRestaurantById(id)
      API->>Ctrl: GET /api/restaurants/{id}
      Ctrl->>Svc: getRestaurantById(id)
      Svc->>Repo: findById(id)
      alt Exists
        Repo-->>Svc: Restaurant
        Svc-->>Ctrl: RestaurantResponse
        Ctrl-->>Page: 200
        Page-->>Visitor: details, contacts, illustrative image
      else Missing
        Repo-->>Svc: empty
        Svc-->>Page: 404 not found
        Page-->>Visitor: retry / Back to Restaurants
      end
    end
```

## F10 — ADMIN restaurant list and counts

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Page as AdminRestaurantPage
    participant API as restaurantApi.getAdminRestaurants
    participant Filter as Spring Security
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    Admin->>Page: Open /admin/restaurants
    Page->>API: getAdminRestaurants()
    API->>Filter: GET /api/admin/restaurants + session
    alt Not ROLE_ADMIN
      Filter-->>Page: 401/403
    else Authorized
      Filter->>Ctrl: proceed
      Ctrl->>Svc: getAllRestaurants()
      Svc->>Repo: findAll(Sort.by("name"))
      Repo-->>Svc: all open + closed entities
      Svc-->>Page: 200 DTO list
      Page->>Page: calculate openCount and closedCount
      Page-->>Admin: management cards and totals
    end
```

## F11 — ADMIN prefill edit form (detail fetch)

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Page as EditRestaurantPage
    participant API as restaurantApi.getAdminRestaurantById
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant Form as RestaurantForm
    Admin->>Page: Click Edit Restaurant for ID
    Page->>Page: verify route ID
    Page->>API: getAdminRestaurantById(id)
    API->>Ctrl: GET /api/admin/restaurants/{id}
    Ctrl->>Svc: getRestaurantById(id)
    Svc->>Repo: findById(id)
    Repo-->>Svc: Restaurant
    Svc-->>Page: RestaurantResponse
    Page->>Form: initialValues from response
    Form-->>Admin: populated editable fields
```

## F12 — ADMIN create restaurant

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Form as RestaurantForm
    participant Page as CreateRestaurantPage
    participant API as restaurantApi / csrfService
    participant Filter as CSRF + ADMIN security
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant DB as MySQL restaurants
    Admin->>Form: Enter restaurant fields; submit
    Form->>Form: required field and phone validation
    Form->>Page: onSubmit(payload)
    Page->>API: createRestaurant(payload)
    API->>Filter: POST /api/admin/restaurants + cookie + CSRF
    Filter->>Ctrl: authorized and token valid
    Ctrl->>Svc: createRestaurant(@Valid request)
    Svc->>Svc: validate; defaults open=true
    Svc->>Repo: saveAndFlush(Restaurant)
    Repo->>DB: INSERT restaurants
    DB-->>Repo: new ID
    Repo-->>Svc: entity
    Svc-->>Page: 201 RestaurantResponse
    Page-->>Admin: success and new restaurant ID
```

## F13 — ADMIN update restaurant fields

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Form as RestaurantForm
    participant Page as EditRestaurantPage
    participant API as restaurantApi / csrfService
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant DB as MySQL restaurants
    Admin->>Form: Edit fields; submit
    Form->>Page: onSubmit(validated payload)
    Page->>API: updateRestaurant(id,payload)
    API->>Ctrl: PUT /api/admin/restaurants/{id} + CSRF/session
    Ctrl->>Svc: updateRestaurant(id,request)
    Svc->>Repo: findById(id)
    Repo-->>Svc: existing Restaurant
    Svc->>Svc: validate and update editable details only
    Svc->>Repo: saveAndFlush(Restaurant)
    Repo->>DB: UPDATE restaurants
    DB-->>Repo: persisted row
    Svc-->>Page: 200 RestaurantResponse
    Page-->>Admin: success and updated name
```

## F14 — ADMIN open/close and public visibility

```mermaid
sequenceDiagram
    autonumber
    actor Admin
    participant Page as AdminRestaurantPage
    participant API as restaurantApi / csrfService
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant DB as MySQL restaurants
    participant Public as RestaurantListPage
    Admin->>Page: Click Close / Open
    Page->>API: updateRestaurantStatus(id,!open)
    API->>Ctrl: PATCH /api/admin/restaurants/{id}/status + CSRF
    Ctrl->>Svc: updateRestaurantStatus(id,{open})
    Svc->>Repo: findById(id)
    Repo-->>Svc: Restaurant
    Svc->>Repo: saveAndFlush with new is_open
    Repo->>DB: UPDATE restaurants SET is_open=...
    DB-->>Repo: persisted
    Svc-->>Page: 200 updated RestaurantResponse
    Page->>Page: refresh ADMIN list and counts
    Public->>DB: via GET /api/restaurants (on refresh)
    DB-->>Public: only is_open=true results
```

## F15 — Local image selection, loading failure and fallback

`RestaurantCard` chooses a bundled local photo by normalized text (biryani first, pizza/Italian next, coastal, spice/Indian, then deterministic ID fallback). The details page has a different legacy **ID-based** photo selection; neither implies restaurant image upload/storage.

```mermaid
sequenceDiagram
    autonumber
    participant Page as RestaurantListPage
    participant Card as RestaurantCard
    participant Assets as Bundled JPEG assets
    Page->>Card: render RestaurantResponse
    Card->>Card: normalize name/description/cuisine
    alt Biryani keyword
      Card->>Assets: biryani.jpg
    else Pizza or Italian
      Card->>Assets: pizza.jpg
    else Coastal / Indian keyword
      Card->>Assets: existing local dining photo
    else No matching keyword
      Card->>Card: ID modulo 3 fallback selection
      Card->>Assets: one existing local photo
    end
    Assets-->>Card: image URL served by Vite
    alt Image cannot load
      Card->>Assets: use food-spread.jpg fallback
    end
```

## F16 — Errors and retry on API operation

```mermaid
sequenceDiagram
    autonumber
    actor User
    participant Page as React page
    participant API as Axios API adapter
    participant Filter as Spring Security
    participant Handler as GlobalExceptionHandler
    participant Ctrl as REST controller/service
    User->>Page: Perform operation
    Page->>API: send request
    API->>Filter: HTTP request
    alt Missing login
      Filter-->>Page: 401
      Page-->>User: sign in / session message
    else Insufficient role or CSRF
      Filter-->>Page: 403
      Page-->>User: access/token error, refresh token when coded
    else Controller validation/not found
      Filter->>Ctrl: permit
      Ctrl->>Handler: exception
      Handler-->>Page: 400/404 ApiResponse
      Page-->>User: error message / retry as supported
    else Success
      Ctrl-->>Page: 200/201
      Page-->>User: results / success view
    end
```

## F17 — Homepage and ADMIN navigation

`Home.jsx` uses `AuthContext` role to show `Explore Restaurants` and `Go to Dashboard` to signed-in users; guests see `Explore Restaurants`, `Login`, `Create Account`. `AdminHome.jsx` links to ADMIN management and public exploration; Navbar includes mobile menu state.

```mermaid
sequenceDiagram
    autonumber
    actor Visitor
    participant Home as Home.jsx
    participant Context as AuthContext
    participant Router as React Router
    participant Guard as ProtectedRoute
    Visitor->>Home: Open /
    Home->>Context: read user/role/loading
    alt Guest
      Home-->>Visitor: Explore / Login / Create Account
    else Logged-in ADMIN
      Home-->>Visitor: Explore / Go to Dashboard
      Visitor->>Router: Navigate /admin
      Router->>Guard: check ADMIN role
      Guard-->>Visitor: AdminHome
      Visitor->>Router: Manage Restaurants
      Router->>Guard: check ADMIN role
      Guard-->>Visitor: AdminRestaurantPage
    else Logged-in CUSTOMER
      Home-->>Visitor: Explore / Go to Dashboard
      Router->>Guard: check CUSTOMER role
      Guard-->>Visitor: CustomerHome placeholder
    end
```

## Not yet representable as implemented sequences

`Category CRUD`, `FoodItem CRUD/menu`, `cart add/remove`, `checkout`, `order placement`, `order status transitions`, `profile update`, `payments`, `delivery tracking` and `image uploads` are **future or incomplete**, and must not be shown in the implemented-flow set. As later phases deliver them, add corresponding diagrams with controller/service/repository method names and new test references.

**References:** `frontend/src/pages/**`, `frontend/src/api/**`, `frontend/src/context/AuthContext.jsx`, `frontend/src/routes/**`, `backend/src/main/java/com/quickbite/controller/**`, `service/**`, `repository/**`, `config/SecurityConfig.java`, `exception/GlobalExceptionHandler.java`.
