# LedgerFlow

Backend invoicing and payment service built with Java 21, Spring Boot, and PostgreSQL.
Multi-tenant B2B Invoice and Payment Processing API.

## Tech Stack
- Java 21, Spring Boot, Maven
- PostgreSQL 16, Flyway, Spring Data JPA (`ddl-auto=validate`)
- Testcontainers (integration & concurrency tests)

## Architecture & Package Layout
Each domain module separates web, business logic, persistence, and API contracts:
- `controller` — REST endpoints & validation
- `service` — service interfaces and `*ServiceImpl` implementations
- `repository` — Spring Data JPA repositories
- `entity` — JPA entities mapped to Flyway schema migrations
- `dto` — request/response DTOs (`CreateRequestDto`, `ResponseDto`) kept separate from entities

## Running Locally
1. Start PostgreSQL 16 (e.g., Docker container on port `5432` or `docker compose up` once configured).
2. Configure datasource properties in `application.yml` / environment variables.
3. Run the application with `./mvnw spring-boot:run` (Flyway applies migrations automatically).