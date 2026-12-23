# VinFast-BE - AGENTS.md

Instructions and guidelines for AI agents working in `VinFast-BE` (`vinfast-be`).

## Tech Stack
- **Java 25 (LTS)**, **Spring Boot 3.5.5** (`com.vinfast:vinfast-be`), **Lombok 1.18.40**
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
- `.agents/skills/java-springboot/SKILL.md`
- `.agents/skills/springboot-security/SKILL.md`
- `.agents/skills/postgresql-optimization/SKILL.md`
- `.agents/skills/springboot-tdd/SKILL.md`
- `.agents/skills/diagram-design/SKILL.md`
- `.agents/skills/understand-domain/SKILL.md`
- `.agents/skills/understand-explain/SKILL.md`
- `.agents/skills/understand-onboard/SKILL.md`
- `.agents/skills/archify/SKILL.md`
- `.agents/skills/archify-pr/SKILL.md`
- [docs/SRS.md](docs/SRS.md)
- [MEMORY.md](MEMORY.md)
- [CONTRIBUTING.md](CONTRIBUTING.md)

## Tooling Hygiene (`INK-Q/agy-fast`)
- **Reads:** Use parallel `read_file` for `<=800`-line files; use `quick_outline` / `read_slices` for large files.
- **Search:** Batch `>=2` `text`/`regex`/`symbol`/`glob`/`git` queries into `batch_search`.
- **Edits & Checks:** Batch multi-file edits into `apply_edits` and parallel shell checks into `run_checks` (subagents without MCP can use `agy-fast-mcp --cli`).
