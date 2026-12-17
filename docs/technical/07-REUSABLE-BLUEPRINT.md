# 07 — Reusable Java Full-Stack Project Blueprint

**Purpose:** use QuickBite as a learning/template reference when starting a *different* capstone. Reuse **techniques and boundaries**, not QuickBite's business assumptions, entities, credentials or copied copyrighted assets.

## Reusable workflow

```mermaid
flowchart TD
    A[Define new business domain] --> B[Requirements and actor-role matrix]
    B --> C[Data model + ER diagram]
    C --> D[Backend package structure]
    D --> E[DTOs + validation + error format]
    E --> F[Controller-Service-Repository APIs]
    F --> G[Security policy + session and CSRF decisions]
    G --> H[React routes + API adapters + reusable components]
    H --> I[Integration tests + UI acceptance]
    I --> J[Architecture and sequence documentation]
    J --> K[Local Git checkpoint + authorized publication]
```

## Pattern translation table

| QuickBite source example | Reusable engineering pattern | Change for another project |
|---|---|---|
| `RestaurantController` | REST route-to-service delegation | Entity/resource path and permissions |
| `RestaurantService` | Business validation, mapping and transactions | Domain rules, uniqueness, lifecycle |
| `RestaurantRepository` | Derived methods and JPQL optional filters | Columns, joins, indexes and search behavior |
| `RestaurantRequest` / `RestaurantResponse` | Separate input and output DTOs | Validation, sensitive fields, response policy |
| `RestaurantForm` + Create/Edit pages | Controlled reusable React form | Fields and business validation |
| `RestaurantCard` | Reusable presentation component | Data model, images and accessibility |
| `AuthService`, `AuthController`, `AuthContext` | Session-based login pattern | Role scheme, login requirements, privacy |
| `SecurityConfig`, `csrfService` | API authorization and CSRF | Deployment origins, security review |
| `schema.sql`, eight entities | Explicit relational modeling and FK constraints | New tables: **do not reuse QuickBite schema unchanged** |
| Integration test classes | Test layers, roles, invalid requests, persistence | Appropriate fixtures and domain cases |

## Example: translating restaurant CRUD to another domain

Suppose a future project is a **library system**:

| QuickBite | Library project |
|---|---|
| `Restaurant` | `Book` |
| `RestaurantRepository` | `BookRepository` |
| `RestaurantService` | `BookService` |
| `AdminRestaurantController` | `AdminBookController` |
| `RestaurantRequest` | `BookRequest` |
| `RestaurantForm` | `BookForm` |
| `GET /api/restaurants` | `GET /api/books` |
| `is_open` | **Not automatically equivalent to** book availability; define new state semantics |

Reuse constructor injection, DTO validation, error handling, frontend form patterns and test approach. **Do not** copy restaurant-specific attributes, `open` status logic, restaurant/food schema relationships or ADMIN policy without reviewing the new problem.

## Reusable backend starter structure

```text
backend/src/main/java/com/example/newproject/
├── config/
│   └── SecurityConfig.java
├── controller/
│   ├── AuthController.java
│   └── <Domain>Controller.java
├── dto/
│   └── <domain>/
│       ├── <Domain>Request.java
│       └── <Domain>Response.java
├── entity/
│   └── <Domain>.java
├── repository/
│   └── <Domain>Repository.java
├── service/
│   └── <Domain>Service.java
├── exception/
│   └── GlobalExceptionHandler.java
└── response/
    └── ApiResponse.java
```

This is a **template**, not an exact QuickBite tree. Name packages for the *new project* and include only modules required by that domain.

## Reusable React starter structure

```text
frontend/src/
├── api/
│   ├── axiosClient.js
│   ├── authApi.js
│   └── <domain>Api.js
├── components/
│   ├── common/
│   └── <domain>/
│       ├── <Domain>Card.jsx
│       └── <Domain>Form.jsx
├── context/
│   └── AuthContext.jsx
├── hooks/
│   └── useAuth.js
├── pages/
│   ├── auth/
│   ├── admin/
│   └── <domain>/
└── routes/
    ├── AppRoutes.jsx
    └── ProtectedRoute.jsx
```

Use the new domain's required state and access rules. Abstract code only after two real uses; avoid generating gratuitous layers or fake features.

## Per-feature documentation template

Copy this checklist for a **newly implemented** feature:

```markdown
### Feature: <name>
- Status: Implemented / Tested / Planned (choose exactly one)
- Actor and permissions:
- User story and acceptance criteria:
- UI entry point and route:
- Endpoint(s) and request/response DTOs:
- Controller -> service -> repository call chain:
- Tables and constraints touched:
- Input validation and business rules:
- Transaction and failure behavior:
- Sequence diagram (Mermaid):
- Tests (class/method names and latest result):
- Known limitations and design tradeoffs:
- Source paths and Git commit:
```

## Start a new project without starting from scratch

1. Copy this documentation *reference set*, the **workflow** and useful patterns; **do not clone QuickBite as if it were the new domain**.
2. Define a new 1-page specification: actors, features, permissions, data relationships and MVP.
3. Draw the **new** ER diagram before coding. Use new tables/columns rather than QuickBite's fixed eight tables.
4. Select and lock the technology stack and architecture deliberately for the new assignment.
5. Initialize a clean repository with an ignore file, setup docs and environment-variable configuration.
6. Implement one vertical slice: entity + repo + service + controller + DTO + test + React view.
7. Validate at API, database and UI levels; avoid assuming a compiled build means a working feature.
8. Record architectural decisions once, update current progress and flow diagrams accurately, and commit only reviewed changes.

## Prompt for an AI coding agent

> First inspect the complete project structure, existing source, tests and documentation. Describe *what is implemented today* versus planned features. Identify the actual architecture (for example React + Spring Boot REST Controller → Service → Repository → JPA), preserve approved stack and schema unless changes are explicitly authorized, and implement one tested feature at a time. Update only affected diagrams, DTO/API contracts, source inventory and acceptance evidence. Do not invent DAO classes, endpoints or successful tests. Do not expose secrets or push commits without explicit permission. Stop and report discrepancies between current source and historical docs.

## How to reuse diagrams responsibly

- **System diagram:** preserve layered boundaries, rename actors and technologies only if genuinely identical.
- **ER diagram:** always regenerate from actual schema; never copy QuickBite's eight-table relationships to a different domain by default.
- **Class diagram:** extract current classes, methods and dependencies; avoid fabricated relationships.
- **Sequence diagram:** represent actual HTTP routes and method calls. For planned features, put diagrams in a separate *proposed design* document and label them clearly.
- **Tests:** link each acceptance claim to evidence from current source and test runs.

See [the architecture](01-SYSTEM-ARCHITECTURE.md), [the schema](02-DATABASE-AND-ENTITIES.md), [method-to-repository mapping](03-BACKEND-INTERACTIONS.md), and [implemented sequence diagrams](04-FUNCTIONAL-SEQUENCES.md) for concrete examples.
