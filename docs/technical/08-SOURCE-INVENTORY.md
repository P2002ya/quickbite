# 08 — Source Tree and Traceability Inventory

**Audited baseline:** GitHub `P2002ya/quickbite`, commit `ccaf64b` — paths under `backend/src/main`, `backend/src/test`, and `frontend/src`, plus associated build/config files. This inventory is a **source-level map**, not the contents of every `.java`/`.jsx` file.

## Backend production sources

```text
backend/
├── pom.xml
├── mvnw / mvnw.cmd
└── src/main/
    ├── resources/
    │   ├── application.properties
    │   └── db/schema.sql
    └── java/com/quickbite/
        ├── QuickbiteApplication.java
        ├── config/
        │   └── SecurityConfig.java
        ├── controller/
        │   ├── AuthController.java
        │   ├── RestaurantController.java
        │   └── AdminRestaurantController.java
        ├── dto/
        │   ├── auth/{LoginRequest,RegisterRequest}.java
        │   ├── restaurant/{RestaurantRequest,RestaurantResponse,RestaurantStatusRequest}.java
        │   └── user/{UpdateProfileRequest,UserResponse}.java
        ├── entity/
        │   ├── {User,Restaurant,Category,FoodItem}.java
        │   ├── {Cart,CartItem,Order,OrderItem}.java
        │   └── {Role,OrderStatus}.java
        ├── exception/
        │   ├── BadRequestException.java
        │   ├── ResourceNotFoundException.java
        │   └── GlobalExceptionHandler.java
        ├── repository/
        │   ├── UserRepository.java
        │   ├── RestaurantRepository.java
        │   ├── CategoryRepository.java
        │   ├── FoodItemRepository.java
        │   ├── CartRepository.java
        │   ├── CartItemRepository.java
        │   ├── OrderRepository.java
        │   └── OrderItemRepository.java
        ├── response/ApiResponse.java
        ├── security/
        │   ├── CustomUserDetailsService.java
        │   ├── CustomAuthenticationEntryPoint.java
        │   └── CustomAccessDeniedHandler.java
        └── service/
            ├── AuthService.java
            └── RestaurantService.java
```

### Key code dependency points

| Source | Dependencies / design intent |
|---|---|
| `QuickbiteApplication` | Spring Boot application entrypoint |
| `SecurityConfig` | Filter chain, session/CSRF repositories, BCrypt/DAO auth provider, credentialed localhost CORS |
| `AuthController` | Delegates register/login/current-user to `AuthService`; owns session establishment/logout protocol |
| `RestaurantController` | Public list/search/detail through `RestaurantService` |
| `AdminRestaurantController` | ADMIN CRUD/status through `RestaurantService` |
| `AuthService` | `UserRepository`, BCrypt, authentication manager |
| `RestaurantService` | `RestaurantRepository`, field validation, `@Transactional`, DTO projection |
| `GlobalExceptionHandler` | HTTP error responses, field-validation map |
| `ApiResponse<T>` | Common JSON response envelope |
| `dto/user/UpdateProfileRequest` | DTO exists; no matching profile REST controller yet |
| `entity/Category`, `FoodItem`, `Cart`, `Order` families | Prepared persistent domain model; not yet functional REST modules |

## Frontend source tree

```text
frontend/
├── package.json
└── src/
    ├── main.jsx
    ├── App.jsx
    ├── index.css
    ├── api/
    │   ├── axiosClient.js
    │   ├── authApi.js
    │   ├── csrfService.js
    │   └── restaurantApi.js
    ├── context/AuthContext.jsx
    ├── hooks/useAuth.js
    ├── routes/
    │   ├── AppRoutes.jsx
    │   └── ProtectedRoute.jsx
    ├── utils/validation.js
    ├── components/
    │   ├── common/{AlertMessage,Button,InputField,LoadingSpinner}.jsx
    │   ├── layout/{Navbar,Footer}.jsx
    │   └── restaurant/{RestaurantCard,RestaurantForm}.jsx
    ├── pages/
    │   ├── Home.jsx
    │   ├── NotFound.jsx
    │   ├── Unauthorized.jsx
    │   ├── auth/{Login,Register}.jsx
    │   ├── customer/CustomerHome.jsx
    │   ├── admin/{AdminHome,AdminRestaurantPage,CreateRestaurantPage,EditRestaurantPage}.jsx
    │   └── restaurant/{RestaurantListPage,RestaurantDetailsPage}.jsx
    ├── styles/{auth,global,restaurant}.css
    └── assets/restaurants/
        ├── biryani.jpg
        ├── pizza.jpg
        ├── fine-dining.jpg
        ├── food-spread.jpg
        └── restaurant-table.jpg
```

Images are illustrative locally bundled assets; they are not uploaded/associated via a restaurant foreign key or image URL field.

## Backend test source inventory

```text
backend/src/test/java/com/quickbite/
├── QuickbiteApplicationTests.java
├── controller/
│   ├── AdminRestaurantControllerIntegrationTests.java
│   ├── AuthControllerIntegrationTests.java
│   ├── RestaurantControllerIntegrationTests.java
│   └── SessionIntegrationTests.java
├── dto/
│   ├── AuthDtoValidationTests.java
│   └── DtoValidationTests.java
├── exception/GlobalExceptionHandlerTests.java
├── repository/RepositoryIntegrationTests.java
├── security/
│   ├── PasswordEncoderTests.java
│   ├── RoleAuthorizationTests.java
│   └── SecurityProtectionTests.java
└── service/
    ├── AuthenticationIntegrationTests.java
    ├── RegistrationIntegrationTests.java
    └── RestaurantServiceIntegrationTests.java
```

## Flow-to-file traceability

| Flow | React entry point | Backend controller | Service and persistence |
|---|---|---|---|
| Application auth restoration | `AuthContext.jsx → authApi.js` | `AuthController.currentUser` | `AuthService → UserRepository` |
| Register | `Register.jsx → authApi.js` | `AuthController.register` | `AuthService → UserRepository` |
| Login | `Login.jsx → authApi.js` | `AuthController.login` | `AuthService → UserRepository` and security context |
| Logout | `Navbar.jsx → authApi.js` | `AuthController.logout` | session and CSRF repositories |
| CSRF token retrieval | `csrfService.js` | `AuthController.csrf` | `HttpSessionCsrfTokenRepository` |
| List and search | `RestaurantListPage.jsx → restaurantApi.js` | `RestaurantController` | `RestaurantService → RestaurantRepository` |
| Public details | `RestaurantDetailsPage.jsx` | `RestaurantController.getRestaurantById` | `RestaurantService → RestaurantRepository` |
| ADMIN list | `AdminRestaurantPage.jsx` | `AdminRestaurantController.getAllRestaurants` | `RestaurantService → RestaurantRepository` |
| ADMIN create | `CreateRestaurantPage.jsx → RestaurantForm.jsx` | `AdminRestaurantController.createRestaurant` | `RestaurantService → RestaurantRepository` |
| ADMIN edit | `EditRestaurantPage.jsx → RestaurantForm.jsx` | `AdminRestaurantController.getRestaurantById/updateRestaurant` | `RestaurantService → RestaurantRepository` |
| ADMIN status | `AdminRestaurantPage.jsx` | `AdminRestaurantController.updateRestaurantStatus` | `RestaurantService → RestaurantRepository` |

## Reading order for debugging

Start with the **React route**; inspect page handler and API adapter, then endpoint in the controller, then service business rules, repository query, entity mapping and `schema.sql`. For 401/403, inspect `AuthContext`, Axios cookies, CSRF adapter, `SecurityConfig`, then the relevant auth integration test. For 400, inspect DTO `@Valid` rules, service validation and `GlobalExceptionHandler`.

## Existing documentation (preserved, not replaced)

- `README.md` — project overview and local setup.
- `AGENTS.md` — coding-agent policy and development rules.
- `docs/MASTER-PROMPT.md` — fixed requirements and implementation context.
- `docs/DEVELOPMENT-ROADMAP.md` — approved fifteen phases.
- `docs/ARCHITECTURE.md` — earlier system overview.
- `docs/DATABASE-DESIGN.md` — approved eight-table schema narrative.
- `docs/PROGRESS.md` and `docs/DECISION-LOG.md` — detailed historical evidence/decisions.

Some older sections in those documents may describe a past handoff (e.g., Phase 5 or Phase 6 as pending); consult the **latest Phase 6 checkpoint at commit `ccaf64b`** and actual source code. This documentation package does not silently rewrite historical docs.

## Updating the inventory after Phase 7+

For every new controller, service, route, DTO or table relationship, record its actual path and update the relevant sequence and class diagrams. Do not mark Category/FoodItem as complete just because the repository interfaces were created earlier. Repeat source inspection when the Git commit changes.
