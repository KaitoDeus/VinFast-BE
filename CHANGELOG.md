# Changelog — VinFast-BE

## [1.0.0] — 2026-12-24 (Production-Ready Release)
### Added
- **Server-side PDF & Branch Analytics:** `PdfReportService` (`OpenPDF 2.0.3` + `ttf-dejavu` Unicode font) exposing `GET /api/v1/reports/invoices/{id}/pdf`, `GET /api/v1/reports/claims/{id}/pdf`, and `GET /api/v1/reports/branch-comparison`.
- **Production Hardening & Ops:**
  - Strict multi-center (`serviceCenter`) isolation across `WarrantyClaimController`, `InventoryController`, `/sc/claims/technicians`, and `/reports/claims/{id}/pdf`.
  - Per-IP sliding-window `RateLimitFilter` (`429 Too Many Requests`) protecting `/api/v1/auth/**` & `/api/v1/portal/**`.
  - Scheduled jobs (`@EnableScheduling`): `PaymentReconciliationService` (expires stale `PENDING` gateway transactions) and `MaintenanceReminderScheduler` (daily overdue invoice email reminders).
  - Optional `X-Device-Api-Key` verification for IoT/MQTT webhook ingestion on `POST /api/v1/tracking/telemetry`.
  - Production artifacts: `application-prod.properties`, `.env.prod.example`, `docker-compose.prod.yml` (PostgreSQL 16 + Redis 7 + MinIO + Prometheus + Grafana), `monitoring/prometheus.yml`, `scripts/backup-postgres.sh`, `docs/PRODUCTION_RUNBOOK.md`, and `.github/workflows/cd.yml` (GHCR publish + gated SSH deploy).
- **Online Payments (`V9`):** `PaymentTransaction` entity, `PaymentGatewayService` (VNPay HMAC-SHA512, MoMo & Stripe HMAC-SHA256, idempotent webhooks, `PAYMENT_SANDBOX_MODE=true` local checkout), `PaymentController`.
- **Customer Portal API:** Public endpoints `/api/v1/portal/warranty-lookup`, `/api/v1/portal/preorder-lookup`, `POST /api/v1/portal/appointments`.
- **Warranty & Supply Chain Controllers:** `AppointmentController`, `SupplyChainController`, `WarrantyPolicyController`, plus safe `GET /api/v1/sc/claims/technicians`.
- **PreOrder & CRUD Completions:** `POST /api/v1/preorders/{id}/convert`, `PUT`/`DELETE` on `Bookings`, `Invoices`, and `Expenses`, plus `PUT /api/v1/auth/me` and `POST /api/v1/auth/me/password`.
- **CI/CD & Docker:** GitHub Actions `.github/workflows/ci.yml`, Docker Compose with Java `25` LTS + PostgreSQL `16` + Mailpit.
- **DB-backed Calendar & VNĐ Financials (`V6`–`V11`):** Persisted `calendar_events`, converted seed money to `NUMERIC(15,2)` VNĐ, real `/cars/*.jpg` paths and unique plates, cleaned duplicate test rows and `BK-2028-007..011`, seeded `PENDING` demo invoices (`INV-2026-DEMO-01`, `INV-2026-DEMO-02`).

### Changed & Fixed
- Upgraded runtime to **Java `25` LTS** & **Spring Boot `3.5.5`**, enabled `ddl-auto=validate`, `open-in-view=false`, and `@EnableSpringDataWebSupport(VIA_DTO)`.
- Fixed all javac deprecation warnings (`@MockBean` → `@MockitoBean`, `PostgreSQLDialect` removed, `new DaoAuthenticationProvider(userDetailsService)`).
- Fixed cross-role RBAC rules in `SecurityConfig` so `EVM_STAFF`, `SC_STAFF`, `SC_TECHNICIAN`, and `CLIENT` operate with zero passive `403` errors.
- Replaced hardcoded `30A-888.88`, `/cars/vf8.png`, and `http://localhost:3000/login` fallbacks with real values and `${FRONTEND_URL}`.
- Fixed `AuthService` concurrent refresh-token deadlock, Mailpit HTML OTP sending, and `WarrantyPolicy.CoverageType.BATTERY_AND_POWERTRAIN`.
