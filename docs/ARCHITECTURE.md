# System Architecture & Technical Specifications — VinFast-BE

## 1. High-Level Topology

`VinFast-BE` runs **Java 25 LTS / Spring Boot 3.5.5** against **PostgreSQL 16** with **Flyway `V1`–`V11`** and **Mailpit SMTP**:

```text
VinFast-FE (Next.js 16.5.3) / External Payment Webhooks
        │
        ├── HTTPS REST (/api/v1/**) ──> SecurityConfig + JwtAuthenticationFilter
        │                               + GlobalExceptionHandler + AuditAspect (@Auditable)
        └── STOMP WS (/ws, /ws/raw) ──> WebSocketConfig + JWT ChannelInterceptor
                                                │
                        ┌───────────────────────┴────────────────────────┐
                        ▼                                                ▼
             Warranty & Service Center                       Fleet, B2C & Payments
     (claim, campaign, policy, appointment,          (preorder, payment, portal, booking,
      inventory, supply-chain, customer,              calendar, client, driver, financial,
      analytics, audit, vehicle)                      telemetry, chat, user)
                        │                                                │
                        └───────────────────────┬────────────────────────┘
                                                ▼
                  PostgreSQL 16 (Flyway V1–V11, ddl-auto=validate, open-in-view=false)
                  + Mailpit SMTP (:1025 / :8025) + Local Disk Attachments
```

---

## 2. Database Schema Migration History (Flyway `V1`–`V11`)

> **Important:** Never edit an applied migration (`V1`–`V11`), or Flyway checksum validation will fail.

| Version | File | Description |
| :--- | :--- | :--- |
| **V1** | `V1__init_schema.sql` | Base schema: users, roles, vehicles, parts, vehicle_parts, warranty_claims, service_history, inventory, campaigns, audit_logs. |
| **V2** | `V2__add_attachment_columns.sql` | Added `attachment_type` and `description` to `claim_attachments`. |
| **V3** | `V3__drop_stale_warranty_claim_id.sql` | Dropped duplicate legacy FK column to standardize `claim_id`. |
| **V4** | `V4__add_fleet_and_platform_tables.sql` | Added fleet/rental/telemetry/chat/booking/financial tables. |
| **V5** | `V5__extend_preorders_schema.sql` | Extended B2C `pre_orders` columns for full deposit tracking. |
| **V6** | `V6__calendar_events_and_schema_alignment.sql` | Added DB-backed `calendar_events`, aligned JPA schema, updated admin email to `admin@vinfast.vn`. |
| **V7** | `V7__convert_seed_amounts_to_vnd.sql` | Widened money columns to `NUMERIC(15,2)` and converted seed amounts to VNĐ. |
| **V8** | `V8__seed_real_vehicle_images_and_plates.sql` | Seeded real `/cars/*.jpg` paths, multi-brand models (`Tesla`/`Hyundai`/`VinFast`), and unique license plates. |
| **V9** | `V9__payment_transactions.sql` | Added `payment_transactions` table and widened `invoices.amount` / `pre_orders.deposit_amount` to `NUMERIC(15,2)`. |
| **V10** | `V10__clean_demo_seed_data.sql` | Removed duplicate `VF 7 Plus` rows and `350 ₫` test invoices; added 2 `PENDING` demo VNĐ invoices (`INV-2026-DEMO-01`, `INV-2026-DEMO-02`); diversified `BK-2028-001..006`. |
| **V11** | `V11__clean_remaining_bookings.sql` | Cleaned remaining `BK-2028-007..011` bookings to diverse clients/vehicles and realistic VNĐ amounts. |

---

## 3. Cross-Cutting Infrastructure
- **JPA / Hibernate:** `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`, auto-detected PostgreSQL dialect, `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)`.
- **Security:** `DaoAuthenticationProvider(userDetailsService)` (Spring Security 6.5 / Boot 3.5), stateless JWT (`jjwt 0.12.3`), `RefreshToken` persistence, strict cross-role RBAC matchers.
- **Payments:** `PaymentGatewayService` verifies VNPay HMAC-SHA512 & MoMo/Stripe HMAC-SHA256 signatures idempotently; local `PAYMENT_SANDBOX_MODE=true` enables full end-to-end checkout demos without merchant secrets.
- **AOP Audit Logging:** `@Auditable` intercepts mutating domain actions and records user, IP, resource, and timestamp in `audit_logs`.
- **Exception Handling:** `GlobalExceptionHandler` maps validation, auth (`401`), access denied (`403`), not found (`404`), conflict (`409`), and server errors (`500`) into consistent JSON payloads.
