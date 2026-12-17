# 02 — Database Documentation and JPA Relationships

## Source of truth and lifecycle

- **Database:** `quickbite_db`, MySQL 8.0, InnoDB, `utf8mb4_unicode_ci`.
- **Exact DDL:** `backend/src/main/resources/db/schema.sql`; uses `CREATE TABLE IF NOT EXISTS` for eight tables.
- **Application mapping:** `backend/src/main/java/com/quickbite/entity/*.java`; eight `@Entity` classes plus enums `Role`, `OrderStatus`.
- **Repository interfaces:** eight Spring Data JPA repositories. `spring.jpa.hibernate.ddl-auto` is configured through `${JPA_DDL_AUTO:validate}`; project startup/validation settings should be checked for the local environment, not assumed to be migrations.
- **Status:** all eight tables and relationships are modeled; live business APIs at this baseline primarily use `users` and `restaurants`. Other repositories are available for future phases.

## Full physical ER diagram (schema-defined foreign keys)

```mermaid
erDiagram
    users ||--o| cart : owns
    users ||--o{ orders : places
    restaurants ||--o{ food_items : offers
    categories ||--o{ food_items : categorizes
    restaurants |o--o{ cart : selected_in
    cart ||--o{ cart_items : holds
    food_items ||--o{ cart_items : selected
    restaurants ||--o{ orders : fulfills
    orders ||--o{ order_items : contains
    food_items ||--o{ order_items : referenced

    users {
      BIGINT id PK
      VARCHAR full_name
      VARCHAR email UK
      VARCHAR password_hash
      VARCHAR phone
      VARCHAR address
      VARCHAR role
      BOOLEAN is_active
      DATETIME created_at
      DATETIME updated_at
    }
    restaurants {
      BIGINT id PK
      VARCHAR name
      VARCHAR description
      VARCHAR cuisine_type
      VARCHAR address
      VARCHAR city
      VARCHAR phone
      BOOLEAN is_open
      DECIMAL rating
      DATETIME created_at
      DATETIME updated_at
    }
    categories {
      BIGINT id PK
      VARCHAR name UK
      VARCHAR description
      BOOLEAN is_active
      DATETIME created_at
      DATETIME updated_at
    }
    food_items {
      BIGINT id PK
      BIGINT restaurant_id FK
      BIGINT category_id FK
      VARCHAR name
      VARCHAR description
      DECIMAL price
      BOOLEAN is_available
      BOOLEAN is_vegetarian
      VARCHAR image_url
      DATETIME created_at
      DATETIME updated_at
    }
    cart {
      BIGINT id PK
      BIGINT user_id FK,UK
      BIGINT restaurant_id FK
      DATETIME created_at
      DATETIME updated_at
    }
    cart_items {
      BIGINT id PK
      BIGINT cart_id FK
      BIGINT food_item_id FK
      INT quantity
      DATETIME created_at
      DATETIME updated_at
    }
    orders {
      BIGINT id PK
      BIGINT user_id FK
      BIGINT restaurant_id FK
      VARCHAR status
      DECIMAL total_amount
      VARCHAR delivery_name
      VARCHAR delivery_phone
      VARCHAR delivery_address
      DATETIME created_at
      DATETIME updated_at
    }
    order_items {
      BIGINT id PK
      BIGINT order_id FK
      BIGINT food_item_id FK
      VARCHAR food_name_snapshot
      DECIMAL unit_price_snapshot
      INT quantity
      DECIMAL line_total
    }
```

**ER reading note:** `cart.restaurant_id` is nullable. `users → cart` is one-to-zero/one because `cart.user_id` has a unique constraint. `cart_items` has an additional unique pair `(cart_id, food_item_id)`, not just an ID uniqueness requirement. The order-line snapshot columns are intentional business-history design.

## Table-by-table specifications

| Table (`@Entity`) | Primary key and major columns | Constraints and purpose |
|---|---|---|
| `users` (`User`) | `id`; `full_name` 100, `email` 150, `password_hash` 255, `phone` 20, optional `address` 500, `role` 20, `is_active`, timestamps | Unique email; stores customer/admin identity; password is a **BCrypt hash**, not plaintext |
| `restaurants` (`Restaurant`) | `id`; `name` 150, optional `description` 1000, `cuisine_type` 100, `address` 500, `city` 100, `phone` 20, `is_open`, `rating DECIMAL(3,2)`, timestamps | Indexed `city`, `is_open`; default open and 0.00 rating |
| `categories` (`Category`) | `id`; `name` 100, optional `description` 255, `is_active`, timestamps | Unique `name`; global categories, not per-restaurant categories |
| `food_items` (`FoodItem`) | `id`, `restaurant_id`, `category_id`, `name` 150, optional `description` 1000, `price DECIMAL(10,2)`, `is_available`, `is_vegetarian`, optional `image_url` 500, timestamps | Restaurant/category FKs; indexed joins and availability; **food item APIs not implemented in source baseline** |
| `cart` (`Cart`) | `id`, `user_id`, nullable `restaurant_id`, timestamps | Unique `user_id` allows at most one cart per user; one-restaurant cart intent represented, enforcement service pending |
| `cart_items` (`CartItem`) | `id`, `cart_id`, `food_item_id`, `quantity`, timestamps | Unique `(cart_id, food_item_id)`; DB `CHECK quantity >= 1` |
| `orders` (`Order`) | `id`, `user_id`, `restaurant_id`, `status`, `total_amount DECIMAL(10,2)`, `delivery_name`, `delivery_phone`, `delivery_address`, timestamps | Customer/restaurant FKs; indexed status; address and recipient snapshot captured in order row |
| `order_items` (`OrderItem`) | `id`, `order_id`, `food_item_id`, `food_name_snapshot`, `unit_price_snapshot DECIMAL(10,2)`, `quantity`, `line_total DECIMAL(10,2)` | `CHECK quantity >= 1`; food name and price snapshots preserve historical order values |

All PKs are `BIGINT AUTO_INCREMENT`. Timestamps use MySQL `DATETIME(6)` in schema; Java lifecycle callbacks `@PrePersist` / `@PreUpdate` manage entity timestamp fields where present. The table values above are source-model facts, **not proof of complete end-user features**.

## Foreign keys and deletion behavior (exact SQL)

| Foreign key | Java relationship | SQL ON DELETE |
|---|---|---|
| `food_items.restaurant_id → restaurants.id` | `FoodItem.restaurant @ManyToOne` | `RESTRICT` |
| `food_items.category_id → categories.id` | `FoodItem.category @ManyToOne` | `RESTRICT` |
| `cart.user_id → users.id` | `Cart.user @OneToOne` | `CASCADE` |
| `cart.restaurant_id → restaurants.id` | `Cart.restaurant @ManyToOne` | `SET NULL` |
| `cart_items.cart_id → cart.id` | `CartItem.cart @ManyToOne` | `CASCADE` |
| `cart_items.food_item_id → food_items.id` | `CartItem.foodItem @ManyToOne` | `CASCADE` |
| `orders.user_id → users.id` | `Order.user @ManyToOne` | `RESTRICT` |
| `orders.restaurant_id → restaurants.id` | `Order.restaurant @ManyToOne` | `RESTRICT` |
| `order_items.order_id → orders.id` | `OrderItem.order @ManyToOne` | `RESTRICT` |
| `order_items.food_item_id → food_items.id` | `OrderItem.foodItem @ManyToOne` | `RESTRICT` |

Do not confuse database `ON DELETE` actions with automatic JPA cascade settings. `Order.items` declares `cascade=PERSIST`; do not assume `REMOVE`. The approved application uses restaurant open/closed state rather than providing a delete API.

## JPA entity class associations

```mermaid
classDiagram
    class User {
      +Long id
      +String fullName
      +String email
      +String passwordHash
      +Role role
      +Boolean active
    }
    class Restaurant {
      +Long id
      +String name
      +String cuisineType
      +String city
      +Boolean open
      +BigDecimal rating
    }
    class Category {
      +Long id
      +String name
      +Boolean active
    }
    class FoodItem {
      +Long id
      +Restaurant restaurant
      +Category category
      +BigDecimal price
      +Boolean available
    }
    class Cart {
      +Long id
      +User user
      +Restaurant restaurant
      +List~CartItem~ items
    }
    class CartItem {
      +Long id
      +Cart cart
      +FoodItem foodItem
      +Integer quantity
    }
    class Order {
      +Long id
      +User user
      +Restaurant restaurant
      +OrderStatus status
      +List~OrderItem~ items
    }
    class OrderItem {
      +Long id
      +Order order
      +FoodItem foodItem
      +String foodNameSnapshot
      +BigDecimal unitPriceSnapshot
    }
    class Role {
      <<enumeration>> CUSTOMER
      ADMIN
    }
    class OrderStatus {
      <<enumeration>> PLACED
      CONFIRMED
      PREPARING
      OUT_FOR_DELIVERY
      DELIVERED
      CANCELLED
    }
    User "1" --> "0..1" Cart
    User "1" --> "0..*" Order
    Restaurant "1" --> "0..*" FoodItem
    Category "1" --> "0..*" FoodItem
    Cart "1" --> "0..*" CartItem
    FoodItem "1" --> "0..*" CartItem
    Restaurant "1" --> "0..*" Order
    Order "1" --> "0..*" OrderItem
    FoodItem "1" --> "0..*" OrderItem
    Cart --> Restaurant
    User --> Role
    Order --> OrderStatus
```

`User` has inverse `@OneToOne(mappedBy="user")` to `Cart`; `Restaurant`, `Category`, `User` and `Order` expose inverse collection mappings. Owning sides are the entity fields with `@JoinColumn`.

## Entity-to-table-to-repository mapping

```mermaid
flowchart LR
    A[AuthService] --> UR[UserRepository]
    B[RestaurantService] --> RR[RestaurantRepository]
    UR --> U[User entity] --> UT[(users)]
    RR --> R[Restaurant entity] --> RT[(restaurants)]
    CR[CategoryRepository] --> C[Category entity] --> CT[(categories)]
    FR[FoodItemRepository] --> F[FoodItem entity] --> FT[(food_items)]
    CAR[CartRepository] --> CA[Cart entity] --> CAT[(cart)]
    CIR[CartItemRepository] --> CI[CartItem entity] --> CIT[(cart_items)]
    OR[OrderRepository] --> O[Order entity] --> OT[(orders)]
    OIR[OrderItemRepository] --> OI[OrderItem entity] --> OIT[(order_items)]
```

Only `AuthService → UserRepository` and `RestaurantService → RestaurantRepository` are implemented **business-service entry points** in this commit. Other repository/entity mappings exist but are not wired to user-facing controllers.

## Design invariants and future implementation obligations

- Restaurant-specific food belongs to one restaurant and one global category (two nonnullable FK columns).
- Cart per user is unique by DB constraint, but **enforcing that all its food items come from one restaurant requires service validation in a future phase**.
- Prices and amounts use `BigDecimal`/`DECIMAL`, not floating point.
- Order snapshots are modeled, but transactional order placement and snapshot population are not implemented yet.
- Persisting a closed restaurant does not automatically prevent public detail lookup; visibility policy needs explicit consideration.
- Sample restaurant card images do **not** live in a restaurant table column; frontend local image selection is a presentation concern.

**References:** `backend/src/main/resources/db/schema.sql`, every class under `backend/src/main/java/com/quickbite/entity/`, repository interfaces under `.../repository/`, and original `docs/DATABASE-DESIGN.md` (left unchanged).
