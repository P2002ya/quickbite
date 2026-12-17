# 03 — Controllers, Service Layer and Repository/DAO Responsibilities

## No direct controller-to-DAO coupling

The requested “Controller and DAO” mapping is supplied here as the **actual** `Controller → Service → Repository` structure. QuickBite does not contain manual `*DAO.java` classes or controller-to-JDBC calls.

```mermaid
flowchart LR
    AC[AuthController] --> AS[AuthService]
    AS --> UR[UserRepository] --> U[(users)]
    AS --> AM[AuthenticationManager]
    RC[RestaurantController] --> RS[RestaurantService]
    ARC[AdminRestaurantController] --> RS
    RS --> RR[RestaurantRepository] --> R[(restaurants)]
    SEC[SecurityConfig] -. role/session/CSRF .-> AC
    SEC -. permissions .-> RC
    SEC -. ADMIN only .-> ARC
    ERR[GlobalExceptionHandler] -. errors .-> AC
    ERR -. errors .-> RC
    ERR -. errors .-> ARC
```

The repository interface declares methods; Spring Data JPA creates a proxy/implementation at runtime. JPA/Hibernate translates queries to SQL. Business validation stays in services.

## Implemented HTTP API contract

The base backend API is `/api`. All response bodies use `ApiResponse<T>`, with fields `success`, `message`, `status`, `data`. When a request fails before reaching a controller (security filter rejection), `CustomAuthenticationEntryPoint` / `CustomAccessDeniedHandler` produce a compatible error envelope.

| HTTP | Path | Controller method | Service method | Repository/other collaborator | Access |
|---|---|---|---|---|---|
| GET | `/api/auth/csrf` | `AuthController.csrf` | — | `CsrfToken`, session CSRF repository | Public |
| POST | `/api/auth/register` | `register` | `AuthService.register` | `UserRepository.existsByEmail`, `saveAndFlush`, `PasswordEncoder` | Public + CSRF |
| POST | `/api/auth/login` | `login` | `AuthService.authenticate`, `getCurrentUser` | `AuthenticationManager`, `UserRepository`; session security context | Public + CSRF |
| GET | `/api/auth/me` | `currentUser` | `AuthService.getCurrentUser` | `UserRepository.findByEmail` | Authenticated |
| POST | `/api/auth/logout` | `logout` | — | `CsrfTokenRepository`, `SecurityContextLogoutHandler` | Authenticated + CSRF |
| GET | `/api/restaurants` | `getOpenRestaurants` | `RestaurantService.getOpenRestaurants` | `RestaurantRepository.findByOpenTrueOrderByRatingDesc` | Public |
| GET | `/api/restaurants/search` | `searchRestaurants` | `RestaurantService.searchRestaurants` | `searchOpenRestaurants` or `findByOpenTrueOrderByRatingDesc` | Public |
| GET | `/api/restaurants/{id}` | `getRestaurantById` | `RestaurantService.getRestaurantById` | `findById` | Public |
| GET | `/api/admin/restaurants` | `getAllRestaurants` | `RestaurantService.getAllRestaurants` | `findAll(Sort.by("name"))` | ADMIN |
| GET | `/api/admin/restaurants/{id}` | `getRestaurantById` | `RestaurantService.getRestaurantById` | `findById` | ADMIN |
| POST | `/api/admin/restaurants` | `createRestaurant` | `RestaurantService.createRestaurant` | `saveAndFlush` | ADMIN + CSRF |
| PUT | `/api/admin/restaurants/{id}` | `updateRestaurant` | `RestaurantService.updateRestaurant` | `findById`, `saveAndFlush` | ADMIN + CSRF |
| PATCH | `/api/admin/restaurants/{id}/status` | `updateRestaurantStatus` | `RestaurantService.updateRestaurantStatus` | `findById`, `saveAndFlush` | ADMIN + CSRF |

**Do not document planned endpoints as available:** `GET /api/categories/**` and `GET /api/food-items/**` are allowed by the security matcher but have **no controller implementation** in this commit. Cart/profile/checkout/orders have role-matchers but no implemented feature controllers. A security matcher does not create an endpoint.

## Main class responsibility table

| Class/file | Responsibility | Key dependencies |
|---|---|---|
| `AuthController.java` | HTTP endpoints, DTO validation, login session persistence / rotation, logout and CSRF token endpoint | `AuthService`, security context and CSRF repositories |
| `AuthService.java` | Email normalization, duplicate check, BCrypt registration, credential authentication, user DTO mapping | `UserRepository`, `PasswordEncoder`, `AuthenticationManager` |
| `RestaurantController.java` | Public list/filter/detail mapping and response wrapping | `RestaurantService` |
| `AdminRestaurantController.java` | ADMIN list/detail/create/update/status mapping and response wrapping | `RestaurantService` |
| `RestaurantService.java` | Validation, optional filter normalization, status/default business actions, DTO mapping, transactions | `RestaurantRepository` |
| `UserRepository.java` | User lookup and existence query | `JpaRepository<User,Long>` |
| `RestaurantRepository.java` | Restaurant list, rating ordering, JPQL optional-filter search, persistence | `JpaRepository<Restaurant,Long>` |
| `SecurityConfig.java` | Route rules, session security, CSRF, BCrypt provider, localhost credentialed CORS | Spring Security infrastructure |
| `CustomUserDetailsService.java` | Loads user authority and authentication details from persistent user | `UserRepository` |
| `GlobalExceptionHandler.java` | Translates validation, bad request, not found and certain security exceptions to JSON | Exception classes, `ApiResponse` |
| `ApiResponse.java` | Standard response envelope | None |

### Method-level collaboration diagram

```mermaid
classDiagram
    class AuthController {
       +register(RegisterRequest)
       +login(LoginRequest)
       +currentUser(Authentication)
       +logout(...)
       +csrf(CsrfToken)
    }
    class AuthService {
       +register(RegisterRequest)
       +authenticate(LoginRequest)
       +getCurrentUser(email)
       -normalizeEmail(email)
       -validatePasswordLength(password)
    }
    class UserRepository {
       <<JpaRepository>>
       +existsByEmail(email)
       +findByEmail(email)
       +saveAndFlush(User)
    }
    class RestaurantController {
       +getOpenRestaurants()
       +searchRestaurants(name,city,cuisineType)
       +getRestaurantById(id)
    }
    class AdminRestaurantController {
       +getAllRestaurants()
       +getRestaurantById(id)
       +createRestaurant(RestaurantRequest)
       +updateRestaurant(id,RestaurantRequest)
       +updateRestaurantStatus(id,RestaurantStatusRequest)
    }
    class RestaurantService {
       +getOpenRestaurants()
       +searchRestaurants(name,city,cuisineType)
       +getRestaurantById(id)
       +getAllRestaurants()
       +createRestaurant(request)
       +updateRestaurant(id,request)
       +updateRestaurantStatus(id,request)
       -validateRestaurantRequest(request)
       -findRestaurant(id)
       -toResponse(Restaurant)
    }
    class RestaurantRepository {
       <<JpaRepository>>
       +searchOpenRestaurants(name,city,cuisineType)
       +findByOpenTrueOrderByRatingDesc()
       +findById(id)
       +saveAndFlush(Restaurant)
    }
    AuthController --> AuthService
    AuthService --> UserRepository
    RestaurantController --> RestaurantService
    AdminRestaurantController --> RestaurantService
    RestaurantService --> RestaurantRepository
```

## Request/response objects and validation

| DTO | Java representation | Main fields/role |
|---|---|---|
| `RegisterRequest` | record with Jakarta validation | Name, email, password, phone, optional address |
| `LoginRequest` | record with Jakarta validation | Email, password |
| `UserResponse` | record | User ID, name, email, phone, address, role, active; excludes password hash |
| `RestaurantRequest` | record with Jakarta validation | Name, description, cuisine type, address, city, phone |
| `RestaurantStatusRequest` | record with Jakarta validation | Required Boolean `open` |
| `RestaurantResponse` | record | ID, core restaurant fields, `open`, `rating`, created/updated timestamps |
| `UpdateProfileRequest` | record | **Present but no profile update controller/service endpoint in baseline** |

`RestaurantService` checks required fields, maximum lengths (name 150, description 1000, cuisine 100, address 500, city 100, phone 20), phone regex `^[+0-9()\- ]{7,20}$`, trims strings, validates positive IDs, and returns DTOs. Create sets `open=true`; `Restaurant` initializes rating `0.00`. Update does not edit rating or open status. Status update edits only `open`.

### How a write reaches MySQL

```mermaid
sequenceDiagram
    autonumber
    participant UI as React CreateRestaurantPage
    participant API as restaurantApi.createRestaurant
    participant HTTP as Axios + CSRF header
    participant Sec as SecurityFilterChain
    participant Ctrl as AdminRestaurantController
    participant Svc as RestaurantService
    participant Repo as RestaurantRepository
    participant SQL as Hibernate/MySQL
    UI->>API: validated form payload
    API->>HTTP: POST /admin/restaurants; X-CSRF-TOKEN
    HTTP->>Sec: HTTP request + session cookie
    Sec->>Sec: authenticate and authorize ADMIN; validate CSRF
    Sec->>Ctrl: permit request
    Ctrl->>Svc: createRestaurant(request)
    Svc->>Svc: validate and normalize fields
    Svc->>Repo: saveAndFlush(entity)
    Repo->>SQL: INSERT restaurants
    SQL-->>Repo: persisted entity and ID
    Repo-->>Svc: Restaurant
    Svc-->>Ctrl: RestaurantResponse
    Ctrl-->>UI: 201 ApiResponse with ID
```

`@Transactional` is applied to write operations and class-level read-only service defaults. Do not move SQL into controllers or use DTOs as entities.

## Error handling and security response behavior

- **400:** `BadRequestException`, invalid JSON or parameter type, and `@Valid` field validation; `MethodArgumentNotValidException` returns field-error map in `data`.
- **401:** no authenticated session / authentication failure; authentication entry point for protected endpoints.
- **403:** authenticated user without ADMIN authority, or missing/invalid CSRF token on state-changing methods.
- **404:** `ResourceNotFoundException`, for example missing restaurant ID.
- **200/201:** standard success envelope; creation returns 201.

A stale login session can retain old authorities even when `/api/auth/me` returns the updated database role; explicitly signing out and back in refreshes authenticated authorities. Do not bypass role checks to "fix" 403.

## Persistence interfaces available for future phases (not live flows)

- `CategoryRepository`: `findByNameIgnoreCase`, `existsByNameIgnoreCase`, `findByActiveTrueOrderByNameAsc`.
- `FoodItemRepository`: queries by restaurant, category, vegetarian status, availability and name search.
- `CartRepository`: find/exists by user ID; `CartItemRepository`: find cart line, counts, and uniqueness lookup.
- `OrderRepository`: customer/restaurant/status/history queries; `OrderItemRepository`: lines by order ID.

These repository methods have no REST controller/service consumer in the published Phase 6 application. They describe **prepared persistence capabilities** rather than implemented user experiences.

**Source anchors:** `backend/src/main/java/com/quickbite/controller/*.java`, `service/*.java`, `repository/*.java`, `config/SecurityConfig.java`, `security/*.java`, `exception/*.java`, `response/ApiResponse.java`.
