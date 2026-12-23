# Development Roadmap (Redirect)

> Tài liệu roadmap chính đã được hợp nhất tại [../ROADMAP.md](../ROADMAP.md).

## Tóm tắt Trạng thái MVP v1.0.0 (`2026-12-24`)
- [x] Java `25` LTS, Spring Boot `3.5.5`, Lombok `1.18.40`, PostgreSQL `16`, Docker Compose + Mailpit.
- [x] Flyway `V1`–`V11`, `ddl-auto=validate`, `open-in-view=false`, `VIA_DTO`.
- [x] Auth JWT + Refresh + Mailpit HTML OTP + Profile/Password endpoints + 0 deprecation warnings.
- [x] Online Payments (VNPay HMAC-SHA512, MoMo/Stripe HMAC-SHA256, Sandbox checkout) & Public Customer Portal (`/api/v1/portal/**`).
- [x] Strict 5-role RBAC + safe `/sc/claims/technicians`, PreOrder→Booking convert, full CRUD on Bookings/Invoices/Expenses.
- [x] `mvn -B test`: **`98/98` PASS**, GitHub Actions CI (`.github/workflows/ci.yml`).
