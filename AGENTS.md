# VinFast-BE - AGENTS.md

Instructions and guidelines for AI agents working in `VinFast-BE` (`vinfast-ev-platform`).

## Tech Stack
- **Java 21**, **Spring Boot 3.2.0** (`com.vinfast:vinfast-ev-platform`)
- **PostgreSQL** + **Flyway** (`src/main/resources/db/migration/V*__*.sql`)
- **Spring Security** + **JWT** (`jjwt` 0.12.3) + **RBAC** (`UserRole`)
- **STOMP WebSocket** (`/ws`, `/ws/raw`), **AOP Audit** (`@Auditable`), **Springdoc OpenAPI** 2.3.0

## Mandatory Rules
- **Response Contract:** New or refactored REST endpoints MUST return `ResponseEntity<ApiResponse<T>>` and use `ApiPagination.fromPage(Page<?>)` (1-based) rather than raw JPA entities.
- **Database Schema:** All schema changes must go through versioned Flyway migrations (`V<next>__<desc>.sql`). Do not rely on `ddl-auto=update`.
- **Security:** Protect non-public endpoints with `@PreAuthorize` or `SecurityConfig`. Never return `temporaryPassword` or secrets in public endpoints.
- **Encoding:** Use UTF-8 for all files, especially Vietnamese strings and email templates.
- **Quality Gate:** Always run `mvn test` before completing tasks.
- **Git Discipline:** `VinFast-BE` is an independent Git repo (`origin` -> `KaitoDeus/VinFast-BE.git`, branch `main`). Commit and `git push origin main` after completing and verifying a task.

## Local Skills & References
- `.agents/skills/vinfast-springboot-backend/SKILL.md`
- `.agents/skills/vinfast-fullstack-qa/SKILL.md`
- [docs/SRS.md](docs/SRS.md)
- [MEMORY.md](MEMORY.md)
- [CONTRIBUTING.md](CONTRIBUTING.md)
