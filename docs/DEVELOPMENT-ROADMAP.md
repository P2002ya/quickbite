# QuickBite — 15-phase roadmap

Seven-day target; no additional expenditure. Follow AGENTS.md. Detailed historical acceptance evidence is in the Phase 1–6 archive.

| Phase | Scope | Status |
|---|---|---|
| 1 | Project Initialization | Completed |
| 2 | Database Schema & Domain Modeling | Completed |
| 3 | Backend Foundation & Repositories | Completed |
| 4 | Authentication & Spring Security | Completed |
| 5 | React Authentication UI | Completed |
| 6 | Restaurant Management | Completed |
| 7 | Categories, Food Items & Search | Completed |
| 8 | Shopping Cart & Intelligent Cart Guardian (+ Phase 8R Recovery) | Completed (`3473387`; manual browser check pending) |
| 9 | Location Intelligence, Cart Serviceability, Profile, Saved Addresses & Account Recovery (`V4` 9A–9E) | **Completed (`9A–9E`)** |
| 10 | Transactional Checkout, Payment Simulation & Retry, Instructions Snapshots & Coupons | **Completed (`4f72393`)** |
| 11 | Smart Kitchen Operations & Real-Time Order Intelligence (`READY`, SSE/Polling, Support, Reviews, Reorder) | **11A verified; 11B verified; 11C verified awaiting acceptance; 11D–11H pending** |
| 12 | Marketplace Control Center, Governance, Support Resolution & Audit Trail | Pending |
| 13 | Premium UX, AI Meal Copilot, Optimization, Personalization & Business Intelligence (`13A–13G`) | Pending |
| 14 | Automated Testing (Backend & Frontend), Security, Monitoring, AI Evaluation & CI | Pending |
| 15 | Recruiter README, Tech Docs, Local/Free Deployment Review & Interview Readiness | Pending |

### Phase 11 staged checklist (existing roadmap)
- **11A — Order Lifecycle Foundation:** **VERIFIED** — centralized transition policy, actor permissions, payment eligibility, active queue filtering, owner read contracts, permitted-action contracts, pessimistic order locking, duplicate/terminal protection, and independent-transaction concurrency tests.
- **11B — Smart Kitchen Dashboard:** **VERIFIED awaiting acceptance** — responsive command center, actual owner-specific counts/queues/history, order cards, elapsed time, dish/item/cooking summaries, on-demand detail modal, search/status/payment filters, sort/clear/refresh, disabled action explanations, loading/empty/error/retry states.
- **11C — Restaurant Operations:** **VERIFIED awaiting acceptance** — action-specific accept/reject/start-preparation/ready APIs, persisted capacity/busy mode, exact boundary, concurrent last-slot protection, busy existing-work progression, reduced-capacity handling, paid-demo rejection policy block, interactive dashboard controls.
- **11D — Real-Time Order Tracking:** Pending — secure SSE/polling fallback, ownership/session validation, after-commit events, reconnection/missed/out-of-order recovery, persisted timeline.
- **11E — Delivery and Cancellation:** Pending — owner delivery progression, approved delivery confirmation, customer cancellation before acceptance, support routing, payment/coupon/cancellation handling.
- **11F — Order Support and Smart Reorder:** Pending — order-specific support, current-price/availability/serviceability reorder, Cart Guardian integration.
- **11G — Verified Reviews:** Pending — delivered eligibility, ownership, duplicate prevention, verified ratings.
- **11H — Final Acceptance:** Pending — full regression/build/browser/responsive/accessibility/security/concurrency/database/docs.

## Seven-Day Development Schedule

| Day | Target Phases | Planned Work |
|---|---|---|
| Day 1 | Phase 1 | Project initialization |
| Day 2 | Phases 2–3 | Database, entities and repositories |
| Day 3 | Phases 4–5 | Authentication, security and React authentication UI |
| Day 4 | Phases 6–8 | Restaurants, categories, food and cart |
| Day 5 | Phases 9–11 | Profile, checkout and orders |
| Day 6 | Phases 12–13 | Admin dashboard and full stack integration |
| Day 7 | Phases 14–15 | Testing, documentation and final delivery |

The seven-day schedule is a development target, not a guaranteed deadline.

---


## Phase 9 Subphases & Phase 13 Controlled Subphases (Frozen V7.0)
- **Phase 9 (`9A–9E`):** **9A** Non-destructive `V4` migration + entities (`customer_addresses`, `password_reset_tokens`, `users.password_updated_at`); **9B** Global delivery location selector & PIN-aware discovery; **9C** Cart PIN serviceability & incompatibility recovery; **9D** Profile & multi-address management; **9E** Secure rate-limited Forgot Password via free env SMTP + cross-session invalidation.
- **Phase 13 (`13A–13G`):** **13A** Design System (`#F97316`/`#C2410C`/`#FFF9F4`); **13B** Compact Restaurant Profile, Public Business Contact/More Info/Get Help, Weekly Opening Hours & Pune-first Marketplace Dataset; **13C** Provider-independent Genuine AI Meal Copilot; **13D** Deterministic `BigDecimal` Meal Optimization Engine; **13E** Explainable Personalized Food Discovery; **13F** Restaurant & Admin Business Intelligence; **13G** Favorites & approved customer polish.
