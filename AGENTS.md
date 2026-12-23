# VinFast-BE - AGENTS.md

Instructions and guidelines for AI agents working in `VinFast-BE` (`vinfast-be`).

## Tech Stack
- **Java 25 LTS**, **Spring Boot 3.5.5** (`com.vinfast:vinfast-be`), **Lombok 1.18.40**
- **PostgreSQL 16** + **Flyway** (`V1`–`V11`, `ddl-auto=validate`, `open-in-view=false`)
- **Spring Security** + **Stateless JWT** (`jjwt 0.12.3`) + **RBAC** (`UserRole`)
- **STOMP WebSocket** (`/ws`, `/ws/raw` with JWT `ChannelInterceptor`), **Mailpit SMTP**, **AOP Audit** (`@Auditable`), **Springdoc OpenAPI 2.3.0**
- **Payments:** `PaymentGatewayService` (VNPay HMAC-SHA512, MoMo/Stripe HMAC-SHA256, `PAYMENT_SANDBOX_MODE=true`)

## Mandatory Rules
- **Response Contract:** Return `ResponseEntity<ApiResponse<T>>` and use `ApiPagination.fromPage(Page<?>)` (1-based) or `@EnableSpringDataWebSupport(VIA_DTO)` rather than raw JPA entities.
- **Database Schema:** All schema changes MUST go through new versioned Flyway migrations (`V<next>__<desc>.sql`). **Never edit `V1`–`V11`** (breaks Flyway checksum).
- **Transactions (`open-in-view=false`):** Keep `@Transactional` / `@Transactional(readOnly = true)` on service/controller boundaries that map lazy relations to DTOs.
- **Security & RBAC:** Protect non-public endpoints with `@PreAuthorize` or `SecurityConfig`. Never return `temporaryPassword`, secrets, or admin PII (use safe endpoints such as `GET /api/v1/sc/claims/technicians`).
- **Tests:** Use `@MockitoBean` (Spring Boot 3.5, never deprecated `@MockBean`) and `@Transactional` in integration tests to avoid DB pollution.
- **Encoding & Config:** Use UTF-8 everywhere and read `${app.frontend.url:${FRONTEND_URL:http://localhost:3000}}` instead of hardcoded URLs.
- **Quality Gate:** Run `mvn -B test` (0 failures, 0 javac deprecation warnings) before completing tasks.
- **Git Discipline:** `VinFast-BE` is an independent Git repo (`origin` -> `KaitoDeus/VinFast-BE.git`, branch `main`). Commit and `git push origin main` separately from `VinFast-FE`.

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
- [docs/SRS.md](docs/SRS.md) · [docs/API_REFERENCE.md](docs/API_REFERENCE.md) · [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md)
- [MEMORY.md](MEMORY.md) · [ROADMAP.md](ROADMAP.md) · [CONTRIBUTING.md](CONTRIBUTING.md) · [CHANGELOG.md](CHANGELOG.md)

## Tooling Hygiene (`INK-Q/agy-fast`)
- **Reads:** Use parallel `read_file` for `<=800`-line files; use `quick_outline` / `read_slices` for large files.
- **Search:** Batch `>=2` `text`/`regex`/`symbol`/`glob`/`git` queries into `batch_search`.
- **Edits & Checks:** Batch multi-file edits into `apply_edits` and parallel shell checks into `run_checks`.
