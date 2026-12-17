# Remitlytics — Core Engine

Java 21 · Spring Boot 3 · PostgreSQL · Flyway · Bucket4j · Docker

A multi-tenant double-entry financial ledger built for transaction integrity and reliable event delivery.

---

## What it solves

Financial APIs cannot tolerate silent data corruption or duplicate charges when clients retry payments. Remitlytics enforces balanced debit/credit entries at the schema level, makes notification delivery idempotent and recoverable, and protects endpoints with per-client rate limiting.

---

## Key engineering decisions

| Area | Decision | Why |
|------|----------|-----|
| **Ledger integrity** | Append-only double-entry schema with Flyway-managed migrations | Every transaction generates balanced CREDIT and DEBIT entries; balances are derived, never overwritten |
| **Idempotency** | Idempotency keys on transaction endpoints | Client retries return the original result instead of creating duplicate charges |
| **Event dispatch** | `@TransactionalEventListener(AFTER_COMMIT)` with `@Async` workers | Notifications fire only after the transaction commits; no phantom alerts on rollbacks |
| **Retry & replay** | Exponential-backoff state machine + dead-letter storage + admin replay endpoints | Failed webhook deliveries are persisted and can be replayed manually |
| **Rate limiting** | Bucket4j token-bucket servlet filter (`@Order(1)`) | 300 req/min per client enforced before requests reach the DispatcherServlet |
| **Testing** | JUnit 5 + Mockito unit and integration tests | Covers worker state transitions, retry paths, and failure recovery |

---

## Tech stack

**Backend:** Java 21, Spring Boot 3.3, Spring Data JPA, Hibernate
**Database:** PostgreSQL 16 (Flyway migrations, row-level transactions)
**Caching & resilience:** Bucket4j, Redis
**DevOps:** Docker, Docker Compose, GitHub Actions
**Testing:** JUnit 5, Mockito

---

## API overview

```http
# Create a draft invoice
POST   /api/v1/invoices
Header: X-API-KEY

# Transition invoice state
PATCH  /api/v1/invoices/{id}/status
Header: X-API-KEY
Body:  { "status": "SENT" | "PAID" | "OVERDUE" }

# Replay a failed webhook delivery
POST   /api/v1/admin/webhooks/{id}/retry
Header: X-API-KEY

Invoice state machine: DRAFT → SENT → PAID / OVERDUE

---

Run locally

git clone https://github.com/Sidharth-Async/remitlytics-core.git
cd remitlytics-core
docker compose up --build -d

- API: http://localhost:8080
- API docs: http://localhost:8080/swagger-ui/index.html

---
