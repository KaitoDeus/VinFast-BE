# GEMINI.md - VinFast-BE Context

Context guide for Gemini / Antigravity models operating in `VinFast-BE` (`vinfast-be`).

## Repository Overview
`VinFast-BE` is a **Java 25 LTS / Spring Boot 3.5.5** REST + STOMP WebSocket backend covering:
1. **Warranty & Service Center:** Claims (`WarrantyClaim`), attachments (`ClaimAttachment`), vehicles & parts (`Vehicle`, `VehiclePart`, `Part`, `Inventory`, `PartAllocation`), campaigns (`ServiceCampaign`), warranty policies (`WarrantyPolicy`), appointments (`Appointment`), AI failure prediction, and AOP audit logs (`AuditLog`).
2. **Fleet, Rental & B2C Pre-order:** Pre-orders (`PreOrder`, incl. `/convert` to Booking), bookings (`Booking`), clients & drivers (`ClientProfile`, `DriverProfile`), DB-backed calendar (`CalendarEvent`), financials (`Invoice`, `Expense`, real VNĐ curves), online payments (`PaymentTransaction`: VNPay/MoMo/Stripe + local sandbox), customer portal (`/api/v1/portal/**`), GPS telemetry & V-GREEN charging stations, and STOMP chat.

## Behavioral Guardrails
1. **Read Before Editing:** Check [MEMORY.md](MEMORY.md), [docs/API_REFERENCE.md](docs/API_REFERENCE.md), and [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) before modifying auth, RBAC, or schema contracts.
2. **Flyway Integrity:** Add new migrations as `V<next>__<desc>.sql`; never alter applied migrations (`V1`–`V11`). Keep `ddl-auto=validate` and `open-in-view=false`.
3. **Security Boundaries:** Never expose `temporaryPassword`, secrets, or cross-role PII. Keep strict role gating aligned with `VinFast-FE` (`ADMIN`, `EVM_STAFF`, `SC_STAFF`, `SC_TECHNICIAN`, `CLIENT`).
4. **Testing & Git:** Use `@MockitoBean` and `@Transactional` in tests, verify `mvn -B test` passes cleanly, then commit and push `origin main` inside `VinFast-BE`.
