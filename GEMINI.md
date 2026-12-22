# GEMINI.md - VinFast-BE Context

Context guide for Gemini / Antigravity models operating in `VinFast-BE` (`vinfast-ev-platform`).

## Repository Overview
`VinFast-BE` is a Spring Boot 3.2 REST + STOMP WebSocket backend covering:
1. **EV Warranty & Service Center:** Claims (`WarrantyClaim`), attachments (`ClaimAttachment`), vehicles & parts (`Vehicle`, `VehiclePart`, `Part`, `Inventory`), service campaigns (`ServiceCampaign`), AI failure prediction, and audit logging.
2. **EV Fleet, Rental & B2C Pre-order:** Pre-orders (`PreOrder`), bookings (`Booking`), clients & drivers (`ClientProfile`, `DriverProfile`), calendar, financials (`Invoice`, `Expense`), GPS telemetry & charging stations (`TelemetryLog`, `ChargingStation`), and STOMP chat (`Conversation`, `ChatMessage`).

## Behavioral Guardrails
1. **Read Before Editing:** Inspect [MEMORY.md](MEMORY.md) and [docs/SRS.md](docs/SRS.md) before modifying auth, JWT, security, or API contracts so known gaps are handled intentionally.
2. **Encoding Hygiene:** Use UTF-8 for all Java source files and templates (avoid mojibake like in `FailurePredictionServiceImpl.java`).
3. **Security Boundaries:** Never expose `temporaryPassword` in public responses; add `@PreAuthorize` to non-public controllers.
4. **Verification & Git:** Run `mvn test`, then commit and push to `origin main` inside `VinFast-BE`.
