# VinFast-BE — AI Agent Master Guide

> **Authoritative backend context** for AI coding assistants working in `VinFast-BE` (`com.vinfast:vinfast-be`).

## 1. Project Profile
| Characteristic | Specification |
| :--- | :--- |
| **System Name** | VinFast Backend (`vinfast-be`) |
| **Architecture** | Headless REST API + STOMP WebSocket |
| **Language & Runtime** | **Java 25 LTS** (`<release>25</release>`), **Lombok 1.18.40** |
| **Framework** | **Spring Boot 3.5.5** (Spring Security, Spring Data JPA, WebSocket, Validation, Cache, Mail, Actuator) |
| **Database & Migrations** | **PostgreSQL 16** + **Flyway `V1`–`V11`** (`flyway-database-postgresql 10.4.1`, `ddl-auto=validate`, `open-in-view=false`) |
| **Auth** | Stateless JWT (`io.jsonwebtoken:jjwt-* 0.12.3`) + Refresh Token rotation + RBAC |
| **Payments & Email** | VNPay (HMAC-SHA512), MoMo/Stripe (HMAC-SHA256), Sandbox checkout, Mailpit SMTP |
| **OpenAPI** | `springdoc-openapi-starter-webmvc-ui 2.3.0` (Bearer JWT scheme) |
| **Testing** | JUnit 5, Mockito (`@MockitoBean`), Spring Security Test, `@Transactional` integration tests |

## 2. Package Layout
```text
src/main/java/com/vinfast/
├── VinFastApplication.java           # @EnableSpringDataWebSupport(VIA_DTO)
├── common/                           # annotation, aspect, config, dto, enums, exception, util
└── domain/                           # analytics, audit, booking, calendar, campaign, chat,
                                      # claim, client, customer, driver, financial, inventory,
                                      # payment, portal, preorder, telemetry, user, vehicle
```

## 3. Core Directives
1. **DTO & Response Contract:** Return `ResponseEntity<ApiResponse<T>>` and DTOs — never raw JPA entities.
2. **Flyway:** Add new migrations as `V<next>__<desc>.sql`; never edit `V1`–`V11`.
3. **Transactions:** Because `open-in-view=false`, keep `@Transactional` / `@Transactional(readOnly = true)` at boundaries mapping lazy relations.
4. **Tests:** Use `@MockitoBean` (not deprecated `@MockBean`), include `.with(csrf())` for `@WebMvcTest` mutating requests, and keep `@Transactional` on DB-writing integration tests.
5. **Security:** Protect non-public routes with `@PreAuthorize` or `SecurityConfig`; never expose `temporaryPassword` or admin PII.
6. **Commands:**
   ```powershell
   docker compose up -d --build
   mvn -B test
   ```
