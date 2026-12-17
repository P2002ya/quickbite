# QuickBite — Database Design (Approved 10-Table Schema)

<!-- QB-CURRENT-START -->
**Current feature maturity (2026-12-17):** Upgraded in Foundation Correction (`FC-03`–`FC-05`) to **10 tables** and **10 JPA entities**, preserving all legacy data (`5` users, `4` restaurants). Three roles (`CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`), owner onboarding/approval/suspension, and `ActiveUserSessionFilter` are implemented (`FC-06`–`FC-12`). Category/FoodItem, cart, and order workflows remain pending for Phases 7–11.
<!-- QB-CURRENT-END -->

**Databases:** `quickbite_db` (local development) and `quickbite_test_db` (isolated tests) — MySQL 8.0+, `InnoDB`, `utf8mb4_unicode_ci`
**Schema Management (Option B):** Non-destructive [schema.sql](../backend/src/main/resources/db/schema.sql) for fresh installations and [V2__fc04_ten_table_upgrade.sql](../backend/src/main/resources/db/migration/V2__fc04_ten_table_upgrade.sql) for upgrading existing 8-table `quickbite_db` instances before Hibernate `spring.jpa.hibernate.ddl-auto=validate` (no Flyway, no `create`/`create-drop`).

---

## 1. Approved Ten-Table Overview

| # | Table Name | JPA Entity | Purpose |
| :--- | :--- | :--- | :--- |
| 1 | `users` | `User` | Registered customers, restaurant owners, and admins, including `address` and `pin_code` |
| 2 | `restaurants` | `Restaurant` | Partner restaurants with nullable unique `owner_id`, `approval_status`, `is_active`, `delivery_fee`, and `pin_code` |
| 3 | `categories` | `Category` | Global food categories shared across all restaurants |
| 4 | `food_items` | `FoodItem` | Menu items linked to a restaurant and a global category |
| 5 | `cart` | `Cart` | One active single-restaurant shopping cart per customer (`@Version` locking) |
| 6 | `cart_items` | `CartItem` | Distinct food items and quantities inside a cart (`@Version` locking) |
| 7 | `orders` | `Order` | Customer orders with `checkout_request_id` idempotency, fee/address/PIN snapshots, receipt confirmation, and `@Version` |
| 8 | `order_items` | `OrderItem` | Historical order line items with food name & unit price snapshots |
| 9 | `restaurant_service_areas` | `RestaurantServiceArea` | Delivery PIN-code serviceability mapping per restaurant |
| 10 | `order_status_history` | `OrderStatusHistory` | Immutable audit trail of order status transitions |

---

## 2. Mermaid ER Diagram

```mermaid
erDiagram
    USERS ||--o| CART : "has active"
    USERS ||--o| RESTAURANTS : "owns (optional)"
    USERS ||--o{ ORDERS : "places"
    USERS ||--o{ ORDER_STATUS_HISTORY : "records"
    RESTAURANTS ||--o{ FOOD_ITEMS : "offers"
    RESTAURANTS ||--o{ RESTAURANT_SERVICE_AREAS : "serves"
    RESTAURANTS ||--o{ CART : "scopes"
    RESTAURANTS ||--o{ ORDERS : "receives"
    CATEGORIES ||--o{ FOOD_ITEMS : "classifies"
    CART ||--o{ CART_ITEMS : "contains"
    FOOD_ITEMS ||--o{ CART_ITEMS : "referenced in"
    ORDERS ||--o{ ORDER_ITEMS : "includes"
    ORDERS ||--o{ ORDER_STATUS_HISTORY : "tracks"
    FOOD_ITEMS ||--o{ ORDER_ITEMS : "ordered as"

    USERS {
        bigint id PK
        varchar full_name
        varchar email UK
        varchar password_hash
        varchar phone
        varchar address
        varchar pin_code
        varchar role
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    RESTAURANTS {
        bigint id PK
        bigint owner_id FK,UK
        varchar name
        varchar description
        varchar cuisine_type
        varchar address
        varchar city
        varchar pin_code
        varchar phone
        varchar approval_status
        varchar rejection_reason
        bigint reviewed_by FK
        datetime reviewed_at
        boolean is_open
        boolean is_active
        varchar suspended_reason
        decimal rating
        decimal delivery_fee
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
        bigint version
        datetime created_at
        datetime updated_at
    }

    CART_ITEMS {
        bigint id PK
        bigint cart_id FK
        bigint food_item_id FK
        int quantity
        bigint version
        datetime created_at
        datetime updated_at
    }

    ORDERS {
        bigint id PK
        bigint user_id FK
        bigint restaurant_id FK
        varchar checkout_request_id
        varchar status
        decimal subtotal_amount
        decimal delivery_fee_snapshot
        decimal total_amount
        varchar delivery_name
        varchar delivery_phone
        varchar delivery_address
        varchar delivery_pin_code
        boolean delivery_confirmed
        datetime delivery_confirmed_at
        bigint version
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

    RESTAURANT_SERVICE_AREAS {
        bigint id PK
        bigint restaurant_id FK
        varchar pin_code
        varchar area_name
        boolean is_active
        datetime created_at
        datetime updated_at
    }

    ORDER_STATUS_HISTORY {
        bigint id PK
        bigint order_id FK
        varchar from_status
        varchar to_status
        bigint changed_by_user_id FK
        varchar note
        datetime created_at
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
  - `address` `VARCHAR(500) NULL` and `pin_code` `VARCHAR(10) NULL` (`chk_users_pin_code`: 6-digit Indian PIN code when set; no separate `delivery_addresses` table)
  - `role` `VARCHAR(20) NOT NULL` (`Role` enum: `CUSTOMER`, `RESTAURANT_OWNER`, `ADMIN`)
  - `is_active` `BOOLEAN NOT NULL DEFAULT TRUE`
  - `created_at`, `updated_at` `DATETIME(6) NOT NULL`

### 3.2 `restaurants` (`Restaurant`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Ownership & Governance:** `owner_id` (`BIGINT NULL`, `UNIQUE uk_restaurants_owner_id`, `fk_restaurants_owner` -> `users(id)` `ON DELETE RESTRICT`), `approval_status` (`VARCHAR(20) DEFAULT 'PENDING'`, `ApprovalStatus`: `PENDING`, `APPROVED`, `REJECTED`), `rejection_reason`, `reviewed_by` (`fk_restaurants_reviewed_by`), `reviewed_at`, `is_active` (`BOOLEAN DEFAULT TRUE`), `suspended_reason`
- **Columns:** `name` (`VARCHAR(150) NOT NULL`), `description` (`VARCHAR(1000) NULL`), `cuisine_type` (`VARCHAR(100) NOT NULL`), `address` (`VARCHAR(500) NOT NULL`), `city` (`VARCHAR(100) NOT NULL`), `pin_code` (`VARCHAR(10) NULL`, `chk_restaurants_pin_code`), `phone` (`VARCHAR(20) NOT NULL`), `is_open` (`BOOLEAN NOT NULL DEFAULT TRUE`), `rating` (`DECIMAL(3,2) NOT NULL DEFAULT 0.00`), `delivery_fee` (`DECIMAL(10,2) NOT NULL DEFAULT 0.00`, `chk_restaurants_delivery_fee`), `created_at`, `updated_at` (`DATETIME(6) NOT NULL`)
- **Indexes:** `idx_restaurants_city (city)`, `idx_restaurants_is_open (is_open)`, `idx_restaurants_approval_status (approval_status)`, `idx_restaurants_is_active (is_active)`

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
- **Foreign Keys & Constraints:**
  - `user_id` `BIGINT NOT NULL` -> `users(id)` (`fk_orders_user`, `ON DELETE RESTRICT`)
  - `restaurant_id` `BIGINT NOT NULL` -> `restaurants(id)` (`fk_orders_restaurant`, `ON DELETE RESTRICT`)
  - `checkout_request_id` `VARCHAR(64) NOT NULL` — `UNIQUE uk_orders_user_checkout_req (user_id, checkout_request_id)`
- **Columns:**
  - `status` `VARCHAR(30) NOT NULL` (`OrderStatus` enum: `PLACED`, `CONFIRMED`, `PREPARING`, `OUT_FOR_DELIVERY`, `DELIVERED`, `CANCELLED`, `REJECTED`)
  - `subtotal_amount`, `delivery_fee_snapshot`, `total_amount` (`DECIMAL(10,2) NOT NULL`, Java `BigDecimal`, `>= 0.00` checks)
  - `delivery_name` (`VARCHAR(100) NOT NULL`), `delivery_phone` (`VARCHAR(20) NOT NULL`), `delivery_address` (`VARCHAR(500) NOT NULL`), `delivery_pin_code` (`VARCHAR(10) NOT NULL`, `chk_orders_delivery_pin_code`)
  - `delivery_confirmed` (`BOOLEAN NOT NULL DEFAULT FALSE`), `delivery_confirmed_at` (`DATETIME(6) NULL`), `version` (`BIGINT NOT NULL DEFAULT 0`)
  - `created_at`, `updated_at` `DATETIME(6) NOT NULL`
- **Indexes:** `idx_orders_user_id`, `idx_orders_restaurant_id`, `idx_orders_status`

### 3.8 `order_items` (`OrderItem`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys & Constraints:**
  - `order_id` `BIGINT NOT NULL` -> `orders(id)` (`fk_order_items_order`, `ON DELETE RESTRICT`)
  - `food_item_id` `BIGINT NOT NULL` -> `food_items(id)` (`fk_order_items_food_item`, `ON DELETE RESTRICT`)
  - `chk_order_items_quantity` `CHECK (quantity >= 1)`, `chk_order_items_unit_price` (`>= 0.00`), `chk_order_items_line_total` (`>= 0.00`)
- **Columns:** `food_name_snapshot` (`VARCHAR(150) NOT NULL`), `unit_price_snapshot` (`DECIMAL(10,2) NOT NULL`), `quantity` (`INT NOT NULL`), `line_total` (`DECIMAL(10,2) NOT NULL`)
- **Indexes:** `idx_order_items_order_id`, `idx_order_items_food_item_id`

### 3.9 `restaurant_service_areas` (`RestaurantServiceArea`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys & Constraints:** `restaurant_id` `BIGINT NOT NULL` -> `restaurants(id)` (`fk_service_areas_restaurant`, `ON DELETE CASCADE`), `uk_restaurant_service_area UNIQUE (restaurant_id, pin_code)`, `chk_service_areas_pin_code`
- **Columns:** `pin_code` (`VARCHAR(10) NOT NULL`), `area_name` (`VARCHAR(100) NULL`), `is_active` (`BOOLEAN NOT NULL DEFAULT TRUE`), `created_at`, `updated_at`
- **Indexes:** `idx_service_areas_pin_code`, `idx_service_areas_is_active`

### 3.10 `order_status_history` (`OrderStatusHistory`)
- **Primary Key:** `id` (`BIGINT AUTO_INCREMENT`)
- **Foreign Keys:** `order_id` `BIGINT NOT NULL` -> `orders(id)` (`fk_order_status_history_order`, `ON DELETE RESTRICT`), `changed_by_user_id` `BIGINT NULL` -> `users(id)` (`fk_order_status_history_user`, `ON DELETE SET NULL`)
- **Columns:** `from_status` (`VARCHAR(30) NULL`), `to_status` (`VARCHAR(30) NOT NULL`), `note` (`VARCHAR(500) NULL`), `created_at` (`DATETIME(6) NOT NULL`)
- **Indexes:** `idx_order_status_history_order_id`, `idx_order_status_history_created_at`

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
