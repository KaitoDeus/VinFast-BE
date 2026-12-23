# Project Memory (`VinFast-BE`)

Verified architectural facts and current status of `VinFast-BE` (last verified: 2026-12-24).

## Repository & Stack
- **Repo:** `https://github.com/KaitoDeus/VinFast-BE.git` (branch `main`).
- **Stack:** Java `25` LTS, Spring Boot `3.5.5`, Lombok `1.18.40`, PostgreSQL `16.16`, Flyway (`V1`–`V11`), `jjwt 0.12.3`, `springdoc-openapi 2.3.0`, STOMP WebSocket (`/ws`, `/ws/raw` w/ JWT `ChannelInterceptor`), Mailpit SMTP, `@Auditable` AOP, GitHub Actions CI (`.github/workflows/ci.yml`).
- **Hibernate/Spring Hygiene:** `ddl-auto=validate`, `open-in-view=false`, `PostgreSQLDialect` removed, `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)`, `@MockitoBean` across tests, `new DaoAuthenticationProvider(userDetailsService)` (**0 javac deprecation warnings**).

## Completed Technical Debt (All Resolved in V6–V11)
- [x] **JWT & Auth Config:** Mapped `.env.example` vars (`JWT_SECRET_KEY`, `JWT_EXPIRATION_MS`) to `app.jwt.*`, added `POST /api/v1/auth/refresh`, Mailpit HTML OTP reset emails, fixed concurrent login refresh-token deadlock, fixed `"ROLE_CLIENT"` prefix, added `PUT /api/v1/auth/me` & `POST /api/v1/auth/me/password`.
- [x] **API & DTO Standardization:** Unified `ApiResponse<T>` / `ApiPagination` (1-based), fixed `EvmClaimController` status filtering, removed `"30A-888.88"` & `"/cars/vf8.png"` hardcoded fallbacks in mappers, replaced hardcoded `http://localhost:3000/login` in `PreOrderService` with `${app.frontend.url}`.
- [x] **Flyway V6–V11 Data Quality:** `V6` (`calendar_events` + schema alignment + `admin@vinfast.vn`), `V7` (VNĐ `NUMERIC(15,2)`), `V8` (real `/cars/*.jpg` + multi-brand + distinct plates), `V9` (`payment_transactions`), `V10` (removed duplicate `VF 7 Plus` rows & `350 ₫` invoices, seeded `PENDING` demo invoices `INV-2026-DEMO-01/02`), `V11` (cleaned remaining `BK-2028-007..011` to diverse clients/vehicles and VNĐ amounts).
- [x] **Cross-Role RBAC & Security:** Read-only `GET` allowances for `SC_STAFF` (`/evm/allocations/**`, `/evm/parts/**`), `EVM_STAFF` (`/sc/inventory/**`), `SC_TECHNICIAN` (`/sc/claims/**`, `POST .../complete`), safe `GET /api/v1/sc/claims/technicians` endpoint (no admin PII leak).
- [x] **New MVP Modules:** `PaymentController` / `PaymentGatewayService` (VNPay HMAC-SHA512, MoMo/Stripe HMAC-SHA256, idempotent webhooks, local sandbox checkout), `CustomerPortalController` (`/api/v1/portal/**`), `AppointmentController`, `SupplyChainController`, `WarrantyPolicyController`, `POST /api/v1/preorders/{id}/convert`, `PUT`/`DELETE` for Bookings/Invoices/Expenses.
- [x] **Test Isolation:** `@Transactional` added across integration tests (`FleetVehicleIntegrationTest`, `FinancialIntegrationTest`, etc.) so `mvn -B test` no longer pollutes DB.

## Production Backlog (Post-MVP, Outside Local Scope)
1. Swap `PAYMENT_SANDBOX_MODE=true` for live VNPay/MoMo/Stripe merchant secrets and HTTPS webhook endpoints.
2. Configure production SMTP credentials (currently Mailpit local) and object storage (S3/MinIO) for `ClaimAttachment` uploads.
3. Connect real MQTT/IoT telemetry producer (currently REST snapshot + STOMP relay + FE route simulator).
4. Optional Redis backing for distributed cache / JWT blacklist in multi-instance deployments.
