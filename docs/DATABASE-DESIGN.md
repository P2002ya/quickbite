# QuickBite — Database Design (Phase 2 Approved Schema)

<!-- QB-CURRENT-START -->
**Current feature maturity (2026-12-17):** All **8 tables** and JPA mappings exist. Authentication and restaurant management are implemented through **Phase 6**, published as **`ccaf64b`**. Category/FoodItem, cart and order workflows are not all implemented simply because their tables and repository interfaces exist. **Phase 7 next.** No database-schema changes are made by this documentation update.
<!-- QB-CURRENT-END -->

**Database:** `quickbite_db` (MySQL 8.0+, `InnoDB`, `utf8mb4_unicode_ci`)
**Schema Management (Option B):** Non-destructive `backend/src/main/resources/db/schema.sql` executed before Hibernate `spring.jpa.hibernate.ddl-auto=validate` (no Flyway, no `create`/`create-drop`).

---

## 1. Approved Eight-Table Overview

| # | Table Name | JPA Entity | Purpose |
| :--- | :--- | :--- | :--- |
| 1 | `users` | `User` | Registered customers and admins, including `users.address` |
| 2 | `restaurants` | `Restaurant` | Partner restaurants and open/closed status |
| 3 | `categories` | `Category` | Global food categories shared across all restaurants |
| 4 | `food_items` | `FoodItem` | Menu items linked to a restaurant and a global category |
| 5 | `cart` | `Cart` | One active single-restaurant shopping cart per customer |
| 6 | `cart_items` | `CartItem` | Distinct food items and quantities inside a cart |
| 7 | `orders` | `Order` | Customer orders with immutable delivery contact/address snapshots |
| 8 | `order_items` | `OrderItem` | Historical order line items with food name & unit price snapshots |

---

## 2. Mermaid ER Diagram

```mermaid
erDiagram
    USERS ||--o| CART : "has active"
    USERS ||--o{ ORDERS : "places"
    RESTAURANTS ||--o{ FOOD_ITEMS : "offers"
    RESTAURANTS ||--o{ CART : "scopes"
    RESTAURANTS ||--o{ ORDERS : "receives"
    CATEGORIES ||--o{ FOOD_ITEMS : "classifies"
    CART ||--o{ CART_ITEMS : "contains"
    FOOD_ITEMS ||--o{ CART_ITEMS : "referenced in"
    ORDERS ||--o{ ORDER_ITEMS : "includes"
    FOOD_ITEMS ||--o{ ORDER_ITEMS : "ordered as"

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar phone
        varchar address
        varchar role
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    RESTAURANTS {
        bigint id PK
        varchar name
        varchar description
        varchar cuisine_type
        varchar address
        varchar city
        varchar phone
        boolean is_open
        decimal rating
        datetime created_at
        datetime updated_at
    }

    CATEGORIES {
        bigint id PK
        varchar name UK
        varchar description
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    FOOD_ITEMS {
        bigint id PK
        bigint restaurant_id FK
        bigint category_id FK
        varchar name
        varchar description
        decimal price
        boolean is_available
        boolean is_vegetarian
        varchar image_url
        datetime created_at
        datetime updated_at
    }

    CART {
        bigint id PK
        bigint user_id FK,UK
        bigint restaurant_id FK
        datetime created_at
        datetime updated_at
    }

    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint food_item_id FK
        int quantity
        datetime created_at
        datetime updated_at
    }

    ORDERS {
        bigint id PK
        bigint user_id FK
        bigint restaurant_id FK
        varchar status
        decimal total_amount
        varchar delivery_name
        varchar delivery_phone
        varchar delivery_address
        datetime created_at
        datetime updated_at
    }

    ORDER_ITEMS {
        bigint id PK
        bigint order_id FK
        bigint food_item_id FK
        varchar food_name_snapshot
        decimal unit_price_snapshot
        int quantity
        decimal line_total
    }
```

---

## 3. Detailed Table & Column Specifications

### 3.1 `users` (`User`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Columns:**
  - `full_name` `VARCHAR(100) NOT NULL`
  - `email` `VARCHAR(150) NOT NULL` — `UNIQUE (uk_users_email)`
  - `password_hash` `VARCHAR(255) NOT NULL` (never plain text)
  - `phone` `VARCHAR(20) NOT NULL`
  - `address` `VARCHAR(500) NULL` (stores the customer's current/default delivery address; no separate `delivery_addresses` table)
  - `role` `VARCHAR(20) NOT NULL` (`Role` enum: `CUSTOMER`, `ADMIN`)
  - `is_active` `BOOLEAN NOT NULL DEFAULT TRUE`
  - `created_at`, `updated_at` `DATETIME(6) NOT NULL`

### 3.2 `restaurants` (`Restaurant`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Columns:** `name` (`VARCHAR(150) NOT NULL`), `description` (`VARCHAR(1000) NULL`), `cuisine_type` (`VARCHAR(100) NOT NULL`), `address` (`VARCHAR(500) NOT NULL`), `city` (`VARCHAR(100) NOT NULL`), `phone` (`VARCHAR(20) NOT NULL`), `is_open` (`BOOLEAN NOT NULL DEFAULT TRUE`), `rating` (`DECIMAL(3,2) NOT NULL DEFAULT 0.00`), `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)
- **Indexes:** `idx_restaurants_city (city)`, `idx_restaurants_is_open (is_open)`

### 3.3 `categories` (`Category`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Columns:** `name` (`VARCHAR(100) NOT NULL`, `UNIQUE uk_categories_name`), `description` (`VARCHAR(255) NULL`), `is_active` (`BOOLEAN NOT NULL DEFAULT TRUE`), `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)
- **Design Note:** Categories are global across QuickBite (not scoped per restaurant).

### 3.4 `food_items` (`FoodItem`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys:**
  - `restaurant_id` `BIGINT NOT NULL` -> `restaurants(id)` (`fk_food_items_restaurant`, `ON DELETE RESTRICT`)
  - `category_id` `BIGINT NOT NULL` -> `categories(id)` (`fk_food_items_category`, `ON DELETE RESTRICT`)
- **Columns:** `name` (`VARCHAR(150) NOT NULL`), `description` (`VARCHAR(1000) NULL`), `price` (`DECIMAL(10,2) NOT NULL`, Java `BigDecimal`), `is_available` (`BOOLEAN NOT NULL DEFAULT TRUE`), `is_vegetarian` (`BOOLEAN NOT NULL DEFAULT FALSE`), `image_url` (`VARCHAR(500) NULL`), `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)
- **Indexes:** `idx_food_items_restaurant_id`, `idx_food_items_category_id`, `idx_food_items_is_available`

### 3.5 `cart` (`Cart`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys & Constraints:**
  - `user_id` `BIGINT NOT NULL` -> `users(id)` (`uk_cart_user_id`, `fk_cart_user`, `ON DELETE CASCADE`) — enforces **one active cart per customer**
  - `restaurant_id` `BIGINT NULL` -> `restaurants(id)` (`fk_cart_restaurant`, `ON DELETE SET NULL`) — enforces **one restaurant per cart** (nullable when empty)
- **Timestamps:** `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)

### 3.6 `cart_items` (`CartItem`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys & Constraints:**
  - `cart_id` `BIGINT NOT NULL` -> `cart(id)` (`fk_cart_items_cart`, `ON DELETE CASCADE`)
  - `food_item_id` `BIGINT NOT NULL` -> `food_items(id)` (`fk_cart_items_food_item`, `ON DELETE CASCADE`)
  - `uk_cart_items_cart_food` `UNIQUE (cart_id, food_item_id)` — prevents duplicate rows for the same food item in a cart
  - `chk_cart_items_quantity` `CHECK (quantity >= 1)`
- **Columns:** `quantity` (`INT NOT NULL`), `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)
- **Index:** `idx_cart_items_food_item_id`

### 3.7 `orders` (`Order`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys:**
  - `user_id` `BIGINT NOT NULL` -> `users(id)` (`fk_orders_user`, `ON DELETE RESTRICT`)
  - `restaurant_id` `BIGINT NOT NULL` -> `restaurants(id)` (`fk_orders_restaurant`, `ON DELETE RESTRICT`)
- **Columns:**
  - `status` `VARCHAR(30) NOT NULL` (`OrderStatus` enum: `PLACED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`)
  - `total_amount` `DECIMAL(10,2) NOT NULL` (Java `BigDecimal`)
  - `delivery_name` `VARCHAR(100) NOT NULL` (snapshot)
  - `delivery_phone` `VARCHAR(20) NOT NULL` (snapshot)
  - `delivery_address` `VARCHAR(500) NOT NULL` (snapshot)
  - `created_at`, `updated_at` `DATETIME(6) NOT NULL`
- **Indexes:** `idx_orders_user_id`, `idx_orders_restaurant_id`, `idx_orders_status`

### 3.8 `order_items` (`OrderItem`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys & Constraints:**
  - `order_id` `BIGINT NOT NULL` -> `orders(id)` (`fk_order_items_order`, `ON DELETE RESTRICT`)
  - `food_item_id` `BIGINT NOT NULL` -> `food_items(id)` (`fk_order_items_food_item`, `ON DELETE RESTRICT`)
  - `chk_order_items_quantity` `CHECK (quantity >= 1)`
- **Columns:** `food_name_snapshot` (`VARCHAR(150) NOT NULL`), `unit_price_snapshot` (`DECIMAL(10,2) NOT NULL`), `quantity` (`INT NOT NULL`), `line_total` (`DECIMAL(10,2) NOT NULL`)
- **Indexes:** `idx_order_items_order_id`, `idx_order_items_food_item_id`

---

## 4. JPA Mapping & Relationship Decisions

- **Lazy Loading:** All `@ManyToOne` and `@OneToOne` relationships explicitly use `FetchType.LAZY` to prevent N+1 queries and unnecessary eager loading.
- **Controlled Cascades:**
  - `Cart -> CartItem` uses `CascadeType.PERSIST`, `CascadeType.MERGE`, and `orphanRemoval = true` because `CartItem` has no independent lifecycle outside its `Cart`.
  - `Order -> OrderItem` uses `CascadeType.PERSIST` only (no `REMOVE` / `ALL`), and all order/historical FKs use `ON DELETE RESTRICT` in MySQL to prevent accidental deletion of historical order records.
- **Monetary Precision:** All monetary columns use SQL `DECIMAL(10,2)` and Java `BigDecimal` (`rating` uses `DECIMAL(3,2)` and `BigDecimal`). `float` and `double` are never used.
- **Enum Storage:** `Role` and `OrderStatus` use `@Enumerated(EnumType.STRING)` for readability and refactor safety.

---

## 5. Fresh Local Environment Initialization & Verification

1. Create the empty database in MySQL Workbench or `mysql` CLI:
   ```sql
   CREATE DATABASE IF NOT EXISTS quickbite_db;
   ```
2. Configure local MySQL credentials in Git-ignored `backend/src/main/resources/application-local.properties` (or set `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`).
3. Start or test the backend (`.\mvnw.cmd test` or `.\mvnw.cmd spring-boot:run`):
   - `spring.sql.init.mode=${SQL_INIT_MODE:always}` runs `classpath:db/schema.sql` (`CREATE TABLE IF NOT EXISTS ...`) **before** Hibernate starts.
   - `spring.jpa.hibernate.ddl-auto=${JPA_DDL_AUTO:validate}` validates all 8 entity mappings against `quickbite_db`.
4. To initialize manually via MySQL CLI/Workbench (if setting `SQL_INIT_MODE=never`): execute [schema.sql](../backend/src/main/resources/db/schema.sql) against `quickbite_db`.
5. Verify tables in MySQL:
   ```sql
   USE quickbite_db;
   SHOW TABLES;
   ```
