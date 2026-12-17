# 01 — System Architecture and MVC Interpretation

## 1. Architecture classification

QuickBite is a **single-page application (SPA) with a layered REST backend**. It follows an MVC-inspired separation of responsibilities, **not traditional server-rendered MVC with JSP views**.

| Concept | Concrete implementation |
|---|---|
| View | React components/pages; Bootstrap and CSS |
| Controller | Spring Boot `AuthController`, `RestaurantController`, `AdminRestaurantController` |
| Model / domain | JPA `User`, `Restaurant`, `Category`, `FoodItem`, `Cart`, `CartItem`, `Order`, `OrderItem` |
| Business/service layer | `AuthService`, `RestaurantService` |
| DAO / persistence abstraction | Spring Data JPA repository interfaces, not manual JDBC DAO implementations |
| ORM | Hibernate/JPA; MySQL 8.0 database |
| Security boundary | `SecurityConfig` filter chain with sessions, BCrypt, roles and CSRF |

### System context

```mermaid
flowchart LR
    Visitor[Guest / Customer / ADMIN] --> Browser[Chrome / mobile browser]
    Browser --> React[React SPA\nVite + Router + Axios]
    React -->|HTTP JSON + session cookie| API[Spring Boot REST API\nlocalhost:8080/api]
    API --> Security[Spring Security filters]
    Security --> Controllers[REST controllers]
    Controllers --> Services[Domain services]
    Services --> Repos[Spring Data JPA repositories]
    Repos --> Hibernate[JPA / Hibernate]
    Hibernate --> DB[(MySQL quickbite_db)]
    React -. local assets .-> Images[Five illustrative JPEGs]
```

Development URLs: frontend `http://localhost:5173`, backend `http://localhost:8080`, database `localhost:3306`. CORS explicitly allows `http://localhost:5173` with credentials. These URLs are **local development configuration**, not a production deployment design.

### Layer dependencies and response direction

```mermaid
flowchart TB
    Pages[React pages and form/card components] --> Client[authApi / restaurantApi]
    Client --> Axios[axiosClient\nwithCredentials = true]
    Axios --> Filter[SecurityFilterChain + CSRF]
    Filter --> Controller[Auth / Restaurant / AdminRestaurant controllers]
    Controller --> DTO[Request DTO + Bean Validation]
    Controller --> Service[AuthService / RestaurantService]
    Service --> Repository[UserRepository / RestaurantRepository]
    Repository --> ORM[Hibernate / JPA]
    ORM --> SQL[(MySQL 8.0)]
    Service --> ResponseDTO[UserResponse / RestaurantResponse]
    ResponseDTO --> ApiResponse[ApiResponse success/message/status/data]
    ApiResponse --> Pages
    Errors[GlobalExceptionHandler and security handlers] -. error responses .-> ApiResponse
```

**Important:** The `Controller → Service → Repository` arrows represent the actual Java method call relationship. `Controller → DTO` denotes deserialization and validation, not a call to a separate DTO service. `ApiResponse<T>` is a response envelope, not a database entity.

## 2. Implemented backend component/class diagram

```mermaid
classDiagram
    class AuthController {
      +csrf()
      +register(RegisterRequest)
      +login(LoginRequest)
      +currentUser(Authentication)
      +logout(...)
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
    class AuthService {
      +register(RegisterRequest) UserResponse
      +authenticate(LoginRequest) Authentication
      +getCurrentUser(email) UserResponse
    }
    class RestaurantService {
      +getOpenRestaurants() List~RestaurantResponse~
      +searchRestaurants(name,city,cuisineType)
      +getRestaurantById(id)
      +getAllRestaurants()
      +createRestaurant(request)
      +updateRestaurant(id,request)
      +updateRestaurantStatus(id,request)
    }
    class UserRepository {
      <<JpaRepository>>
      +findByEmail(email)
      +existsByEmail(email)
    }
    class RestaurantRepository {
      <<JpaRepository>>
      +findByOpenTrueOrderByRatingDesc()
      +searchOpenRestaurants(name,city,cuisineType)
      +findById(id)
      +saveAndFlush(restaurant)
    }
    class User {
      <<Entity>>
    }
    class Restaurant {
      <<Entity>>
    }
    class SecurityConfig {
      <<Configuration>>
    }
    class GlobalExceptionHandler {
      <<RestControllerAdvice>>
    }
    AuthController --> AuthService
    RestaurantController --> RestaurantService
    AdminRestaurantController --> RestaurantService
    AuthService --> UserRepository
    RestaurantService --> RestaurantRepository
    UserRepository --> User
    RestaurantRepository --> Restaurant
    SecurityConfig ..> AuthController : filters requests
    SecurityConfig ..> RestaurantController : filters requests
    SecurityConfig ..> AdminRestaurantController : filters requests
    GlobalExceptionHandler ..> AuthController : handles exceptions
    GlobalExceptionHandler ..> RestaurantController : handles exceptions
    GlobalExceptionHandler ..> AdminRestaurantController : handles exceptions
```

Repository methods such as `saveAndFlush`, `findById`, and `findAll` are inherited from `JpaRepository`. `AuthenticationManager`, `SecurityContextRepository`, `CsrfTokenRepository` and `PasswordEncoder` are framework collaborators of the authentication flow.

## 3. Domain model overview

```mermaid
classDiagram
    class User {
      +Long id
      +String email
      +Role role
      +Boolean active
    }
    class Restaurant {
      +Long id
      +String name
      +String city
      +Boolean open
    }
    class Category {
      +Long id
      +String name
      +Boolean active
    }
    class FoodItem {
      +Long id
      +BigDecimal price
      +Boolean available
    }
    class Cart {
      +Long id
    }
    class CartItem {
      +Long id
      +Integer quantity
    }
    class Order {
      +Long id
      +OrderStatus status
      +BigDecimal totalAmount
    }
    class OrderItem {
      +Long id
      +String foodNameSnapshot
      +BigDecimal unitPriceSnapshot
    }
    User "1" --> "0..1" Cart : owns
    User "1" --> "0..*" Order : places
    Restaurant "1" --> "0..*" FoodItem : offers
    Category "1" --> "0..*" FoodItem : groups
    Restaurant "0..1" <-- "0..*" Cart : selected for
    Cart "1" --> "0..*" CartItem : contains
    FoodItem "1" <-- "0..*" CartItem : selected as
    Restaurant "1" --> "0..*" Order : fulfills
    Order "1" --> "0..*" OrderItem : contains
    FoodItem "1" <-- "0..*" OrderItem : referenced
```

The class association above describes the **persisted domain model**, not evidence that cart and order use cases are implemented. See [02 — Database](02-DATABASE-AND-ENTITIES.md) for exact SQL foreign keys and delete behavior.

## 4. React composition and data ownership

```mermaid
flowchart TD
    main[main.jsx] --> BrowserRouter[BrowserRouter]
    BrowserRouter --> Provider[AuthProvider]
    Provider --> App[App.jsx]
    App --> Navbar[Navbar]
    App --> Routes[AppRoutes]
    App --> Footer[Footer]
    Routes --> Public[Home / Login / Register]
    Routes --> Restaurant[RestaurantListPage / RestaurantDetailsPage]
    Routes --> Protected[ProtectedRoute]
    Protected --> Admin[AdminHome / AdminRestaurantPage]
    Protected --> AdminForms[CreateRestaurantPage / EditRestaurantPage]
    Protected --> Customer[CustomerHome placeholder]
    AdminForms --> Form[RestaurantForm reusable component]
    Restaurant --> Card[RestaurantCard]
    Provider -->|useAuth| Public
    Provider -->|useAuth| Protected
    Restaurant --> RestaurantAPI[restaurantApi.js]
    AdminForms --> RestaurantAPI
    Public --> AuthAPI[authApi.js]
    RestaurantAPI --> Axios[axiosClient]
    AuthAPI --> Axios
    AuthAPI --> Csrf[csrfService]
    RestaurantAPI --> Csrf
```

React state controls forms and loading/errors; the backend database is the persistence source of truth. The browser's `user.role` controls **navigation**, while Spring Security independently enforces **server-side authorization**.

## 5. Responsibility boundaries

- **Page/component:** collect input, show loading/data/errors, navigate, never execute SQL.
- **API adapter:** construct HTTP requests, attach CSRF headers for writes, never implement business rules.
- **Controller:** map route and HTTP verb, validate request DTO, delegate to service, format API response.
- **Service:** enforce business validation, map entity to DTO, manage transactions.
- **Repository:** database access methods; derived queries/JPQL; no HTTP awareness.
- **Entity/SQL:** persistent structure and relational constraints.
- **Security:** authenticate session and authorize routes independent of React.

## 6. Technical constraints and non-claims

- `RestaurantController.getRestaurantById` calls the shared service without checking `is_open`; **closed restaurants may still be retrievable by known ID** even though public list/search hide them. This is a review item, not an assertion that visibility is fully restricted.
- There is no image URL field on `restaurants`. Card images are locally bundled illustrations selected by name/cuisine; the details page uses the original ID-based image fallback in this commit.
- The application is currently configured for local development. Don't infer production hardening, rate limiting, deployment, payment integration, frontend automated test coverage or implemented ordering from the architecture diagram.

**Implementation evidence:** `backend/src/main/java/com/quickbite/{controller,service,repository,entity,config}`, `frontend/src/{main.jsx,App.jsx,context,routes,pages,api,components}`, and `backend/src/main/resources/db/schema.sql` at commit `ccaf64b`.
