# 05 — Frontend Structure, Routing and Security Model

## React runtime structure

The root in `frontend/src/main.jsx` mounts `StrictMode → BrowserRouter → AuthProvider → App`. `App` renders the shared `Navbar`, page `AppRoutes`, and `Footer`; Bootstrap and `index.css` supply styling.

```mermaid
flowchart TD
    Main[main.jsx] --> Browser[BrowserRouter]
    Browser --> Auth[AuthProvider]
    Auth --> Shell[App.jsx]
    Shell --> Nav[Navbar.jsx]
    Shell --> Routes[AppRoutes.jsx]
    Shell --> Foot[Footer.jsx]
    Routes --> Public[Home / Login / Register]
    Routes --> Browse[RestaurantListPage]
    Routes --> Details[RestaurantDetailsPage]
    Routes --> Guard[ProtectedRoute]
    Guard --> Admin[AdminHome / AdminRestaurantPage]
    Guard --> Forms[CreateRestaurantPage / EditRestaurantPage]
    Guard --> Customer[CustomerHome placeholder]
    Forms --> RF[RestaurantForm.jsx]
    Browse --> Card[RestaurantCard.jsx]
    Auth --> UA[useAuth.js]
    UA --> Guard
    UA --> Nav
```

### Client routes (as committed)

| Route | Element | Access and behavior |
|---|---|---|
| `/` | `Home` | Public; role-aware buttons |
| `/login` | `Login` | Public; authenticated users are redirected to role dashboard |
| `/register` | `Register` | Public CUSTOMER registration |
| `/restaurants` | `RestaurantListPage` | Public open restaurant list and search |
| `/restaurants/:id` | `RestaurantDetailsPage` | Public restaurant details (lookup by ID) |
| `/customer` | `CustomerHome` | CUSTOMER, placeholder |
| `/admin` | `AdminHome` | ADMIN dashboard/navigation |
| `/admin/restaurants` | `AdminRestaurantPage` | ADMIN list/status controls |
| `/admin/restaurants/new` | `CreateRestaurantPage` | ADMIN creation form |
| `/admin/restaurants/:id/edit` | `EditRestaurantPage` | ADMIN edit form |
| `/unauthorized` | `Unauthorized` | Public error UI |
| `*` | `NotFound` | Catch-all |

`ProtectedRoute.jsx` waits for authentication restoration; unauthenticated users are redirected to `/login`, forbidden roles to `/unauthorized`. **The backend separately verifies authority on HTTP requests**. Client navigation checks alone do not secure APIs.

## UI/component responsibilities

| Component/page | Main state | Calls or composition |
|---|---|---|
| `Home` | `user`, `loading` from context | Links to restaurants and login/dashboard based on role |
| `Login` | credentials, form errors, submitting | `useAuth().login`, dashboard navigation |
| `Register` | registration fields and validation | `useAuth().register` |
| `Navbar` | `menuOpen`, `loggingOut` | Role-aware links and `useAuth().logout` |
| `RestaurantListPage` | filters, applied filters, data, loading, errors, refresh counter | `getOpenRestaurants`, `searchRestaurants`, `RestaurantCard` |
| `RestaurantDetailsPage` | route ID, details, loading, error, image fallback | `getRestaurantById`; public contact/details; menu placeholder |
| `AdminRestaurantPage` | restaurant list, counts, loading, `updatingId`, success/error | `getAdminRestaurants`, `updateRestaurantStatus` |
| `RestaurantForm` | controlled input fields and validation error | Reusable create/edit form with `onSubmit` callback |
| `CreateRestaurantPage` | submitting, error, created restaurant | `createRestaurant`; success links |
| `EditRestaurantPage` | fetched restaurant, submitting/error/success and retry | `getAdminRestaurantById`, `updateRestaurant`, `RestaurantForm` |
| `RestaurantCard` | no persistent React image state in committed image fix | Local image selection + fallback; details link |
| `CustomerHome` | none substantive | Placeholder, not a functioning food/order dashboard |

### UI/data path: example create restaurant

```mermaid
flowchart LR
    A[CreateRestaurantPage] --> B[RestaurantForm]
    B -->|validated payload callback| A
    A --> C[restaurantApi.createRestaurant]
    C --> D[csrfService.getCsrfHeaders]
    C --> E[axiosClient.post]
    E --> F[Spring Security + Controller]
    F --> G[RestaurantService]
    G --> H[RestaurantRepository]
    H --> I[(MySQL restaurants)]
    F -->|ApiResponse RestaurantResponse| A
    A --> J[Success screen with ID]
```

`RestaurantForm` does basic client checks; server Bean Validation and `RestaurantService` are authoritative. `AdminRestaurantPage` reloads after a successful status change. The details page and card are distinct components and currently have **different image selection logic**.

## Authentication architecture

```mermaid
flowchart TD
    LoginUI[Login / Register UI] --> AuthContext[AuthContext]
    AuthContext --> AuthAPI[authApi.js]
    AuthAPI --> CSRF[csrfService.js]
    AuthAPI --> Axios[axiosClient.js]
    CSRF --> Axios
    Axios -->|withCredentials true| Filter[SecurityFilterChain]
    Filter --> Ctrl[AuthController]
    Ctrl --> Service[AuthService]
    Service --> Manager[AuthenticationManager]
    Manager --> Details[CustomUserDetailsService]
    Details --> Users[UserRepository -> users]
    Ctrl --> Session[HttpSessionSecurityContextRepository]
    Filter --> Gate[Role authorization and CSRF enforcement]
```

- Authentication **type:** server-side session. `authApi` uses Axios configured with `withCredentials: true`; browser sends the session cookie. No JWT access/refresh token implementation is present.
- **Passwords:** `BCryptPasswordEncoder(10)` for registration/authentication. `AuthService` enforces a maximum 72 UTF-8 byte password input and normalizes emails to lowercase.
- **Roles:** `CUSTOMER` and `ADMIN`; registration always creates CUSTOMER. ADMIN is not self-assignable through public registration.
- **Session persistence:** login changes session ID, applies a CSRF authentication strategy, and explicitly stores `SecurityContext`; `/auth/me` retrieves the current user; logout invalidates context/session.
- **Authorization:** `/api/admin/**` requires `ROLE_ADMIN`; `/api/cart/**`, `/api/customer/**`, `/api/profile/**`, `/api/checkout/**`, `/api/orders/**` have CUSTOMER restriction **even where controllers are not yet implemented**.
- **CSRF:** session token repository, header name `X-CSRF-TOKEN`. Non-GET writes fetch token from `/api/auth/csrf`; token cache is refreshed/cleared after auth changes or on selected forbidden errors.
- **CORS:** local origin `http://localhost:5173`, credentials permitted, allowed methods GET/POST/PUT/PATCH/DELETE/OPTIONS. Different deployment domains require deliberate CORS/cookie policy updates.
- **401 vs 403:** 401 for unauthenticated request; 403 for insufficient authorization or invalid/missing CSRF token. A valid React `user.role` display does not guarantee the active Spring Security session has matching authority; re-login is sometimes needed after role changes.

### Security boundary diagram

```mermaid
sequenceDiagram
    participant Browser as Browser/React
    participant API as Axios with cookie and X-CSRF-TOKEN
    participant Filter as Spring Security Filter Chain
    participant Controller as AdminRestaurantController
    Browser->>API: POST create restaurant
    API->>Filter: request
    alt Not authenticated
      Filter-->>Browser: 401
    else Authenticated but not ADMIN
      Filter-->>Browser: 403
    else ADMIN but CSRF invalid
      Filter-->>Browser: 403
    else ADMIN and valid CSRF
      Filter->>Controller: call createRestaurant
      Controller-->>Browser: 201 success
    end
```

## UI and error-state details

- Axios client uses `baseURL=http://localhost:8080/api`, `timeout=15000` and JSON headers. This is hardcoded for local dev, not production-ready environmental configuration.
- React pages include loading/empty/error states and retry mechanisms where implemented. Invalid restaurant IDs are rejected in page logic before fetch.
- Admin status button locks while a status request is in progress; admin forms lock during submission and show a success state to discourage duplicate writes.
- `RestaurantCard` assigns local images based on name/cuisine keywords; its fallback is a local food image. **Illustrative images are not restaurant-uploaded data.** `RestaurantDetailsPage` still uses its earlier ID-based selection from three images.
- The demo UI uses Bootstrap responsive grid and custom CSS in `frontend/src/styles/{global,auth,restaurant}.css` loaded by `frontend/src/index.css`.

## Security limitations and maintenance recommendations (not implemented)

1. Production HTTPS, secure cookie attributes, cross-origin behavior and deployment configuration must be reviewed before internet exposure.
2. Login rate limiting, session revocation and secure ADMIN provisioning are not demonstrated here.
3. Add explicit policy for `GET /api/restaurants/{id}` when the restaurant is closed.
4. Audit user privacy and authorization for future cart and order resources by authenticated user ID.
5. Add frontend automated tests and broader accessibility testing. Phase 6 browser checks are not a substitute.

**Source anchors:** `frontend/src/{main.jsx,App.jsx,context/AuthContext.jsx,api/*.js,routes/*.jsx,pages/**/*.jsx,components/**/*.jsx,styles/*.css}`; `backend/src/main/java/com/quickbite/{config,security,controller,service}`.
