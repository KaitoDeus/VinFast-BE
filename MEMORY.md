# Project Memory (`VinFast-BE`)

Verified architectural facts, conventions, and known technical debt in `VinFast-BE` (last verified: 2026-12-23).

## Repository & Stack
- **Repo:** `https://github.com/KaitoDeus/VinFast-BE.git` (branch `main`).
- **Stack:** Java 25 (LTS), Spring Boot 3.5.5, Lombok 1.18.40, PostgreSQL 16, Flyway (`V1`–`V5`), `jjwt` 0.12.3, Springdoc OpenAPI 2.3.0, STOMP WebSocket (`/ws`, `/ws/raw`), `ConcurrentMapCacheManager`, `@Auditable` AOP, 27 test files.

## Known Gaps & Technical Debt
1. **JWT Config Mismatch:** `.env.example` defines `JWT_SECRET_KEY` / `JWT_EXPIRATION_MS`, whereas `JwtTokenProvider` reads `app.jwt.secret` / `app.jwt.expiration-ms` (unmapped in `application.properties`, falling back to hardcoded defaults).
2. **Dual API Response Style:** Fleet/B2C endpoints return `ApiResponse<T>` + DTOs + 1-based `ApiPagination`; legacy Warranty/Admin endpoints return raw JPA entities / 0-based `Page<Entity>`.
3. **Inconsistent Error Payloads:** `GlobalExceptionHandler` returns `{timestamp, status, error, message}` for most errors and `{success, errorCode, error, message}` for auth errors instead of `ApiResponse<T>`.
4. **Role Prefix & Auth Gaps:**
   - `AuthService.registerUser` assigns `"ROLE_CLIENT"` while `CustomUserDetailsService` prepends `"ROLE_"` to `role.getName()`.
   - `AuthService.sendPasswordResetOtp` stores OTP without sending email; no `/refresh` endpoint exists.
   - `POST /api/v1/preorders` (public) currently returns `temporaryPassword` in the response body.
   - `CalendarController`, `TelemetryController`, `ReportsRestController`, `PredictionController`, `DashboardController` lack `@PreAuthorize`.
5. **OpenAPI & DDL/Seeding:**
   - `OpenApiConfig` uses `basicAuth` instead of Bearer JWT and omits `/api/v1` in group paths.
   - `spring.jpa.hibernate.ddl-auto=update` runs alongside Flyway; `spring-boot-starter-mail` is duplicated in `pom.xml`.
6. **Stubs & Encoding:**
   - `FailurePredictionServiceImpl.java` contains mojibake in Vietnamese strings.
   - `AIPredictionService.calculateModelRiskScore` hardcodes `totalVehiclesOfModel = 1000`; `FinancialService.getFinancialOverview` uses synthetic 12-month curves; `CalendarService.manualEvents` is in-memory only (`CopyOnWriteArrayList`); `EvmClaimController.list` ignores non-empty `status` param.
