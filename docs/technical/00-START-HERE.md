# QuickBite — Technical Documentation Index

**Source baseline:** [`P2002ya/quickbite`, `main`, commit `ccaf64b`](https://github.com/P2002ya/quickbite/tree/ccaf64b) (Phase 6 closure, 17 December 2026).
**Purpose:** engineer onboarding, maintenance, interviews, and a **reusable reference for future Java full-stack projects**.
**Evidence:** inspected committed `backend/src/main`, `frontend/src`, `schema.sql`, source configuration, and existing test inventory; Phase 6 terminal verification reported **112 backend tests passed** and Vite build **135 modules transformed**. These are historical results, not a new test execution by this documentation package.

## Read in this order

| Document | Contents | Audience |
|---|---|---|
| [01 — Architecture](01-SYSTEM-ARCHITECTURE.md) | Architecture views, what MVC means here, major class/component diagrams, interaction boundaries | Full-stack developers |
| [02 — Database and entities](02-DATABASE-AND-ENTITIES.md) | All eight schema tables, constraints, ER diagram, JPA class relationships, mappings | Backend developers |
| [03 — Controllers, services, repositories](03-BACKEND-INTERACTIONS.md) | Endpoint-by-endpoint call mapping, Java responsibility matrix, validation and errors | API maintainers |
| [04 — Functional sequence diagrams](04-FUNCTIONAL-SEQUENCES.md) | Implemented registration, authentication, listing/search/details and ADMIN create/edit/status flows | Developers, testers |
| [05 — React and security](05-FRONTEND-SECURITY.md) | React route/component tree, data fetching, session/CSRF, route authorization | Frontend/security developers |
| [06 — Tests and operations](06-TESTING-OPERATIONS.md) | Existing test classes, running locally, security checks, limitations | Maintainers |
| [07 — Project reuse blueprint](07-REUSABLE-BLUEPRINT.md) | How to reuse patterns for another capstone without copying QuickBite business rules | Future projects |
| [08 — Source inventory](08-SOURCE-INVENTORY.md) | Source-code map and traceability anchors | Everyone |

## Scope and accuracy rules

- **Implemented in this baseline:** registration, login, current-session lookup and logout; CSRF token retrieval; public restaurant list, search and details; ADMIN restaurant list, detail, create, update and open/close status; React authentication, route protection and responsive restaurant pages.
- **Structured but not implemented as workflows:** Category, FoodItem, Cart, CartItem, Order and OrderItem entities and repositories exist. At this commit there are **no corresponding category/food/cart/checkout/order REST controllers or services**. `CustomerHome` is a placeholder. Therefore no sequence diagram should depict those features as operational.
- **Architecture terminology:** The Java backend is `@RestController → @Service → JpaRepository → Hibernate → MySQL`; React is the browser UI. It is not a Servlet/JSP/DAO application. Spring Data repositories fill the **DAO/persistence responsibility**, but are not concrete handwritten DAO classes.
- **Diagram fidelity:** Mermaid diagrams show code-level behavior of the referenced commit. Planned designs, risks and proposed improvements are labeled explicitly.
- **Authoritative project history:** Existing `docs/PROGRESS.md`, `docs/DECISION-LOG.md`, `docs/MASTER-PROMPT.md`, `docs/ARCHITECTURE.md`, `docs/DATABASE-DESIGN.md`, and the 15-phase `docs/DEVELOPMENT-ROADMAP.md` remain untouched. This is a separate technical reference set, not a replacement or architectural change.

## How to keep this documentation reusable

When functionality is added, update the **relevant diagram, API table, flow and tests**. Document only features present in code. Record the version/commit, and keep the past version in Git history. Never overwrite the team's historical decisions merely to simplify the documentation.

**Privacy:** This package contains no real user credentials, session cookies, tokens, MySQL passwords or private `.env` contents.
