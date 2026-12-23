---
name: vinfast-springboot-backend
description: Backend development standards and conventions for VinFast-BE (Java 25 LTS, Spring Boot 3.5.5, PostgreSQL 16, Flyway V1-V11, JWT/RBAC, WebSocket STOMP, Payments). Use when adding or modifying controllers, services, entities, migrations, or security rules in VinFast-BE.
---

# VinFast-BE Spring Boot Development Skill

## Stack & Environment
- **Runtime:** Java `25` LTS, Spring Boot `3.5.5` (`com.vinfast:vinfast-be`), Lombok `1.18.40`, Maven.
- **Database:** PostgreSQL `16` with Flyway (`V1`–`V11`), `ddl-auto=validate`, `open-in-view=false`.
- **Security:** Stateless JWT (`jjwt 0.12.3`, `JwtTokenProvider`, `JwtAuthenticationFilter`) + strict RBAC (`UserRole`).
- **Realtime & Email:** STOMP WebSocket (`/ws`, `/ws/raw` w/ JWT `ChannelInterceptor`), Mailpit SMTP.
- **Payments:** `PaymentGatewayService` (VNPay HMAC-SHA512, MoMo/Stripe HMAC-SHA256, `PAYMENT_SANDBOX_MODE=true`).

## Mandatory Conventions
1. **Unified Response Contract:** Return `ResponseEntity<ApiResponse<T>>`, use `ApiPagination.fromPage(Page<?>)` (1-based) or `VIA_DTO`, and never expose raw JPA entities.
2. **Database & Flyway Migrations:** Never edit applied migrations (`V1`–`V11`). Add new changes as `V<next>__<description>.sql`. Keep `@Transactional` on boundaries mapping lazy relations (`open-in-view=false`).
3. **Security & RBAC:** Protect every non-public endpoint with `@PreAuthorize` or `SecurityConfig`. Never return `temporaryPassword` or admin PII.
4. **Testing & Verification:** Use `@MockitoBean` (not `@MockBean`) and `@Transactional` in integration tests. Run `mvn -B test` (0 failures, 0 deprecation warnings) before committing and pushing `origin main` in `VinFast-BE`.
