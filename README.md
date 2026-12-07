# LedgerFlow

Backend invoicing and payment service built with Java 21, Spring Boot, and PostgreSQL.
Multi-tenant B2B Invoice and Payment Processing API.

## Tech Stack
- Java 21, Spring Boot 3, Maven
- PostgreSQL 16, Flyway, Spring Data JPA (`ddl-auto=validate`)
- Jakarta Bean Validation (`@Valid`, `@Validated`) & Spring `ProblemDetail` (RFC 7807 / RFC 9457)
- Testcontainers (integration & concurrency tests)

## Architecture & Package Layout
Each domain module separates web, business logic, persistence, and API contracts:
- `controller` — REST endpoints, `@Valid` request bodies, `@Validated` query/path parameters, and `@PageableDefault` pagination/sorting
- `service` — service interfaces and `*ServiceImpl` implementations enforcing tenant scoping and business rules as well as mapping logic for request/response DTOs and entities
- `repository` — Spring Data JPA repositories with tenant-scoped queries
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

## Running Locally
1. Start PostgreSQL 16 (e.g., Docker container on port `5432` or `docker compose up` once configured).
2. Configure datasource properties in `application.yml` / environment variables.
3. Run the application with `./mvnw spring-boot:run` (Flyway applies migrations automatically).
4. Verify endpoints and RFC 7807 `ProblemDetail` error responses (`400`, `404`, `409`) via `curl` against `http://localhost:8080`.