# QuickBite — Agent instructions

Seven-day Java full-stack capstone target; zero additional budget. Continue existing project, never restart. Current status lives only in [PROGRESS.md](docs/PROGRESS.md).

## Non-negotiable rules
- Java 21, Spring Boot 4.2.0, Spring MVC/Security/Data JPA, Hibernate, MySQL 8; React 19, Vite 6, JavaScript, Bootstrap 5, Lucide React (`lucide-react`), React Router 7, Axios, Maven Wrapper and npm. Preserve dependencies and lockfiles. No JWT, OAuth, TypeScript, Redux, Next.js, Docker, microservices or paid services without approval.
- React → Axios → Spring Security → Controller → Service → Repository → JPA/Hibernate → MySQL. Controllers delegate; services enforce rules and transactions; repositories persist. Preserve feature DTOs, Bean Validation, ApiResponse<T> and global exception handling.
- Sixteen tables (`users`, `restaurants`, `categories`, `food_items`, `cart`, `cart_items`, `orders`, `order_items`, `restaurant_service_areas`, `order_status_history`, `favorites`, `reviews`, `coupons`, `coupon_redemptions`, `customer_addresses`, `password_reset_tokens`); non-destructive `schema.sql`, `V2__fc04_ten_table_upgrade.sql`, `V3__fourteen_table_and_ready_status.sql`, `V4__phase9_addresses_and_password_reset.sql`, and `ddl-auto=validate`. BigDecimal money, one restaurant per cart, availability and quantity checks, PIN serviceability validation, server-calculated totals, valid order transitions (`READY`, `REJECTED`), ownership checks, delivery/instruction/food/price/discount snapshots. See [MASTER-PROMPT.md](docs/MASTER-PROMPT.md) V7.0 rules.
- Preserve BCrypt 10, `CUSTOMER`/`RESTAURANT_OWNER`/`ADMIN` roles, server-side sessions, active-user session verification (`ActiveUserSessionFilter`), session fixation protection, explicit context persistence, CSRF, credentialed localhost CORS, deny-by-default authorization. Public registration `CUSTOMER` or `RESTAURANT_OWNER` only (never `ADMIN`). Never expose credentials or disable security to pass tests. Keep local secrets ignored (`application-local.properties`, `application-test-local.properties`).
- Integration tests target isolated `quickbite_test_db` (`test` profile), never `quickbite_db`.
- Source code is implementation evidence; report conflicts with approved requirements before changing anything. Do not treat planned features as implemented.

## Lightweight phase workflow

- Before a phase read AGENTS.md, docs/PROGRESS.md and the relevant roadmap row. Inspect relevant source and tests. Consult MASTER-PROMPT.md, architecture, database, authentication and decisions only as needed. Historical archives and technical documentation are reference-only, not mandatory context.
- One approved phase at a time. Explain scope, files, code and verification in beginner-friendly steps; preserve working code. No scope/dependency changes without approval.
- At closure run backend tests, frontend build and relevant integration, responsive UI and image checks. Report actual evidence and limitations; do not invent results.
- Update only the current checkpoint and append one concise phase summary (up to 15 lines) in PROGRESS.md; change the relevant roadmap status. Update DECISION-LOG.md only for material decisions; other documents only when their contracts change. Do not rewrite full files or duplicate status across documents. Final technical documentation review belongs to Phase 15.
- Verify branch/remote, review changes and secrets, stage only intended files, commit locally, verify status. Obtain explicit approval before pushing; fetch and resolve conflicts safely, verify synchronization after push. No destructive SQL, reset or force push without approval. Stop for approval before next phase.
- Use free tools only. For manual coding provide file paths, commands and complete code for edited source files when useful; documentation uses targeted edits. Preserve UTF-8. Never request secret-bearing files.

## Reference documents
- [Master specification](docs/MASTER-PROMPT.md) — requirements and exclusions.
- [Roadmap](docs/DEVELOPMENT-ROADMAP.md) — fixed phase order.
- [Architecture](docs/ARCHITECTURE.md), [Database](docs/DATABASE-DESIGN.md), [Authentication](docs/AUTHENTICATION.md) — technical contracts.
- [Decisions](docs/DECISION-LOG.md), [Technical index](docs/technical/00-START-HERE.md) — reference only.
- [README](README.md) — setup and portfolio overview.
