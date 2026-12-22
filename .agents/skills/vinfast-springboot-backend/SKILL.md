---
name: vinfast-springboot-backend
description: Backend development standards and conventions for VinFast-BE (Java 21, Spring Boot 3.2, PostgreSQL, Flyway, JWT/RBAC, WebSocket STOMP). Use when adding or modifying controllers, services, entities, migrations, or security rules in VinFast-BE.
---

# VinFast-BE Spring Boot Development Skill

## Stack & Environment
- **Runtime:** Java 21, Spring Boot 3.2.0 (`com.vinfast:vinfast-ev-platform`), Maven (`pom.xml`).
- **Database:** PostgreSQL with Flyway (`src/main/resources/db/migration/V1..Vn`).
- **Security:** Stateless JWT (`JwtTokenProvider`, `JwtAuthenticationFilter`) + RBAC (`UserRole` enum).
- **Realtime:** STOMP WebSocket (`/ws`, `/ws/raw`, `/topic`, `/queue`, `/user`).

## Mandatory Conventions
1. **Unified Response Contract:**
   - All new or refactored REST endpoints MUST return `ResponseEntity<ApiResponse<T>>` (from `com.vinfast.evplatform.common.dto.ApiResponse`).
   - Paginated endpoints MUST use `ApiPagination.fromPage(Page<?>)` (1-based `currentPage`).
   - Never expose raw JPA entities from controllers (always map to DTOs).
2. **Database & Flyway Migrations:**
   - Add schema changes as versioned Flyway scripts (`V<next>__<description>.sql`) under `src/main/resources/db/migration/`.
3. **Security & RBAC:**
   - Protect every non-public endpoint with `@PreAuthorize` or explicit `SecurityConfig` matchers.
   - Never return `temporaryPassword` or secrets in public API responses.
4. **Verification & Git:**
   - Run `mvn test` before committing, then commit and `git push origin main` in `VinFast-BE`.
