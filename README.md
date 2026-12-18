# LedgerFlow

Backend invoicing and payment service built with Java 21, Spring Boot, and PostgreSQL.
Multi-tenant B2B Invoice and Payment Processing API.

## Tech Stack
- Java 21, Spring Boot 4.2.0, Maven (Jackson 3 / `tools.jackson`)
- PostgreSQL 16 (Alpine), Flyway, Spring Data JPA (`ddl-auto=validate`)
- Jakarta Bean Validation (`@Valid`, `@Validated`) & Spring `ProblemDetail` (RFC 7807 / RFC 9457)
- Spring Scheduling (`@EnableScheduling`, `@Scheduled`)
- Spring Boot Actuator (`/actuator/health`)
- Docker & Docker Compose (multi-stage build, non-root runtime, named volume persistence)
- Testcontainers (integration & concurrency tests)

## Architecture & Package Layout
Each domain module separates web, business logic, persistence, and API contracts:
- `controller` — REST endpoints, `@Valid` request bodies, `@Validated` query/path parameters, `@RequestHeader` idempotency support, and `@PageableDefault` pagination/sorting
- `service` — service interfaces and `*ServiceImpl` implementations enforcing tenant scoping, pessimistic locking, and business rules as well as mapping logic for request/response DTOs and entities
- `idempotency` — request fingerprinting (`RequestHashUtil`), `REQUIRES_NEW` key reservation/state store (`IdempotencyStore`), execution & cached replay orchestration (`PaymentIdempotencyService`), and scheduled expiration cleanup (`IdempotencyCleanupJob`)
- `repository` — Spring Data JPA repositories with tenant-scoped queries and bulk cleanup queries
- `entity` — JPA entities mapped to Flyway schema migrations (extending `Auditable` with Hibernate `@CreationTimestamp` and `@UpdateTimestamp`)
- `dto` — request/response DTOs (`Create*Request`, `*Response`) kept separate from entities, including response-level `BigDecimal` scale normalization
- `common` — shared base classes (`Auditable`) and global error handling (`GlobalExceptionHandler`)

## Week 1 Milestones & Capabilities
- **Domain Modules:** Implemented end-to-end **Organization**, **Customer**, and **Invoice** workflows (`Entity -> Repository -> Service -> Controller`).
- **Strict Tenant Scoping:** Scoped customer and invoice lookups and queries by organization (`organizationId`, `findByIdAndOrganizationId`, and tenant-scoped existence checks) to prevent cross-tenant access.
- **Audit Timestamps:** Added `Auditable` (`@MappedSuperclass`) using `Instant` (`timestamptz`) with Hibernate `@CreationTimestamp` and `@UpdateTimestamp` (flushed before DTO mapping on creation so timestamps are immediately populated in responses).
- **Financial Precision & Display Normalization:** Persisted monetary values in `BigDecimal` with full database precision while normalizing display scale (2 decimal places with `RoundingMode.HALF_UP`) in response DTO mappers.
- **RFC 7807 / RFC 9457 Error Handling:** Implemented `GlobalExceptionHandler` (`@RestControllerAdvice`) returning `application/problem+json` (`ProblemDetail`) with `type` (`about:blank`), `title`, `status`, `detail`, `instance`, and contextual extension fields:
  - `400 Bad Request` for bean validation errors (`MethodArgumentNotValidException`), parameter constraint violations (`ConstraintViolationException`), type mismatches (`MethodArgumentTypeMismatchException`), missing parameters (`MissingServletRequestParameterException`), malformed JSON (`HttpMessageNotReadableException`), and invalid arguments (`IllegalArgumentException`).
  - `404 Not Found` for missing entities (`EntityNotFoundException`, `NoSuchElementException`).
  - `409 Conflict` for uniqueness and database constraint conflicts (`DataIntegrityViolationException`, including duplicate invoice numbers within an organization).

## Week 2 Milestones & Capabilities
- **Payment Module & Ledger Updates:** Implemented `POST /api/v1/payments` and tenant-scoped `GET` lookup/query endpoints (`/{organizationId}/{paymentId}`, `/by-reference`, `/invoice/{invoiceId}`, and status queries), enforcing currency matching, payable invoice states (`DRAFT`, `VOID`, `PAID` rejected), non-overpayment balance checks, and automatic `PARTIALLY_PAID` / `PAID` invoice transitions.
- **Pessimistic Invoice Locking:** Locked target invoices during payment recording via `findByIdAndOrganizationIdForUpdate` (`PESSIMISTIC_WRITE`) inside a `@Transactional` boundary to serialize concurrent balance updates and prevent race-condition overpayments.
- **Tenant-Scoped `Idempotency-Key` Support:** Added `idempotency_keys` persistence with a composite `(organization_id, idempotency_key)` unique constraint, status tracking (`IN_PROGRESS`, `COMPLETED`, `FAILED`), and SHA-256 request payload fingerprinting (`RequestHashUtil`) over normalized payment fields.
- **Atomic Reservation & Cached Response Replay:** Reserved keys in `REQUIRES_NEW` transactions via `IdempotencyStore` (handling `DataIntegrityViolationException` races), serialized `PaymentResponse` (`201 Created` + `Location` header) into `response_body` on completion using Jackson 3 (`tools.jackson`), replayed cached responses on duplicate retries without re-charging, and returned `409 Conflict` (`application/problem+json`) on payload mismatches or active in-flight conflicts.
- **Scheduled Expired Key Cleanup:** Added `IdempotencyCleanupJob` (`@Scheduled`, `@Transactional`) backed by `IdempotencyKeyRepository.deleteExpiredKeys` (`idx_idempotency_expires`) and configurable via `ledgerflow.idempotency.cleanup.enabled` and `ledgerflow.idempotency.cleanup.cron` in `application.yml`.

## Week 3 Milestones & Capabilities
- **N+1 Query Elimination:** Applied `@EntityGraph` on `Invoice` and `Payment` repository queries and verified zero N+1 queries across invoice filter and DTO lookup paths.
- **Benchmark Dataset Seeding:** Seeded `120,000` `invoices` rows (`24,000` per organization) to establish realistic multi-tenant volume for `EXPLAIN (ANALYZE, BUFFERS)` query benchmarking.
- **Standardized `EXPLAIN (ANALYZE, BUFFERS)` Benchmarking:** Added `src/test/resources/scripts/explain-invoice-filters.sh` (writing logs to `target/explain/explain-invoices-*.txt`) to benchmark four `ORDER BY created_at DESC LIMIT 20` invoice filter variants across initial and warm-cache runs on `120,000` seeded rows (`0` `Seq Scan` nodes across all runs).
- **Flyway `V3` Composite B-Tree Index:** Added `idx_invoices_org_customer_created_at` on `invoices (organization_id, customer_id, created_at DESC)` and refreshed statistics with `ANALYZE invoices;`, cutting warm customer-scoped invoice query time (`organization_id + customer_id`) from `12.962 ms` (`hit=2179`) to `0.210 ms` (`hit=23`, direct `Index Scan` with no sort).
- **Benchmark Documentation:** Recorded pre-`V3` and post-`V3` initial and warm-cache execution times, buffer hits/reads, index rationale, and key query plans in `PERFORMANCE.md`.

## Week 4 Milestones & Capabilities
- **Containerized Runtime:** Built `ledgerflow:week4` via a multi-stage `Dockerfile` running as non-root user `10001` with Java 21 preview features (`--enable-preview`) and Spring Boot Actuator health checks (`/actuator/health`).
- **Docker Compose Stack:** Added `compose.yaml` orchestrating `postgres:16-alpine` (with healthcheck and `ledgerflow_pgdata` named volume) and `ledgerflow-api` on a shared Docker network (`ledgerflow_default`).
- **Migration & Data Continuity:** Validated Flyway `V1`–`V3` migrations on the containerized volume and migrated existing data (`organizations`, `customers`, `invoices`, `payments`) into `ledgerflow_pgdata`.

## Running with Docker Compose

1. Ensure no host or legacy PostgreSQL instance is already using port `5432` (or remap the host port via `POSTGRES_PORT=55432`).
2. Build and start PostgreSQL 16 and LedgerFlow together:

   ```bash
   docker compose up -d --build
   ```

3. Verify both containers are running and healthy:

   ```bash
   docker compose ps
   curl -sS http://localhost:8080/actuator/health
   ```

4. Day-to-day commands:
  - Stop containers (keeps `ledgerflow_pgdata`): `docker compose down`
  - Tail API logs: `docker compose logs -f ledgerflow`
  - Full reset (wipes `ledgerflow_pgdata`): `docker compose down -v`
5. Restoring a legacy `pg_dump`: if restoring a plain SQL dump that contains `CREATE TABLE` statements, stop `ledgerflow`, reset the `public` schema (`DROP SCHEMA public CASCADE; CREATE SCHEMA public; GRANT ALL ON SCHEMA public TO ledgerflow;`), import the dump, and start `ledgerflow` again so Flyway tables do not collide.

## Running Locally (Maven / IDE)

1. Start only PostgreSQL 16 via Compose:

   ```bash
   docker compose up -d postgres
   ```

2. Configure datasource and optional `ledgerflow.idempotency.cleanup` properties in `application.yml` or environment variables.
3. Run the application with `./mvnw spring-boot:run` (Flyway applies migrations automatically; Hibernate runs with `ddl-auto=validate`).
4. Verify endpoints, `Idempotency-Key` replay / `409` conflict behavior, and RFC 7807 `ProblemDetail` error responses (`400`, `404`, `409`) via `curl` against `http://localhost:8080`.