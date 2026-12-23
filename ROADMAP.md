# Roadmap Phát triển MVP — VinFast-BE

**Ngày bắt đầu:** `2026-12-23`  
**Ngày hoàn thành MVP v1.0:** `2026-12-24` *(tăng tốc hoàn tất toàn bộ 4 giai đoạn)*  
**Repository:** `VinFast-BE` (`com.vinfast:vinfast-be`)

---

## Bảng Tiến độ Tổng quan

| Giai đoạn | Phạm vi | Trạng thái | Tỷ lệ |
| :--- | :--- | :--- | :--- |
| Giai đoạn 1: Chuẩn hóa Nền tảng & Bảo mật | Java `25`, Boot `3.5.5`, Flyway `V1`–`V11`, JWT, RBAC | **Hoàn tất** | 100% |
| Giai đoạn 2: Auth, PreOrder & Fleet Core | Refresh, Profile/Password, Booking/Vehicle/Client/Driver CRUD | **Hoàn tất** | 100% |
| Giai đoạn 3: Financials, Realtime WS, Payments & Warranty | VNĐ real curves, Calendar DB, STOMP JWT, VNPay/MoMo/Stripe, Portal | **Hoàn tất** | 100% |
| Giai đoạn 4: Testing, CI/CD & Đóng gói MVP | `98/98` tests PASS, `0` warnings, Docker Compose, `ci.yml`, Docs | **Hoàn tất** | 100% |

---

## Checklist Chi tiết Đã Hoàn Thành

### Giai đoạn 1: Chuẩn hóa Nền tảng & Bảo mật
- [x] Refactor package `com.oem.evwarranty` → `com.vinfast` và xóa tên cũ.
- [x] Nâng cấp runtime lên **Java `25` LTS**, **Spring Boot `3.5.5`**, **Lombok `1.18.40`**; xóa trùng `spring-boot-starter-mail`.
- [x] Đồng bộ cấu hình JWT (`.env.example` ↔ `application.properties` ↔ `JwtTokenProvider`), `jjwt 0.12.3`.
- [x] Khởi tạo Docker Compose đồng bộ **PostgreSQL `16` + Mailpit + Spring Boot JDK `25`**.
- [x] Bật `ddl-auto=validate`, `open-in-view=false`, xóa `PostgreSQLDialect`, thêm `@EnableSpringDataWebSupport(VIA_DTO)`.
- [x] Xử lý **0 javac deprecation warnings** (`@MockitoBean`, `new DaoAuthenticationProvider(userDetailsService)`).

### Giai đoạn 2: Auth, PreOrder & Fleet Core
- [x] Sửa `AuthService.registerUser` (`CLIENT` prefix), thêm `POST /api/v1/auth/refresh`, sửa deadlock refresh token khi đăng nhập đồng thời.
- [x] Hoàn thiện gửi email HTML OTP qua Mailpit SMTP; thêm `PUT /api/v1/auth/me` & `POST /api/v1/auth/me/password`.
- [x] Xóa `temporaryPassword` khỏi response công khai `POST /api/v1/preorders`; thay hardcode `http://localhost:3000/login` bằng `${FRONTEND_URL}`.
- [x] Thêm `POST /api/v1/preorders/{id}/convert` chuyển đơn đặt cọc sang `Booking`.
- [x] Đầy đủ `PUT`/`DELETE` cho `Bookings`, `Invoices`, `Expenses`.
- [x] Flyway `V8` thêm ảnh thật `/cars/*.jpg`, biển số riêng biệt, xóa fallback `"30A-888.88"` & `"/cars/vf8.png"` trong mappers.

### Giai đoạn 3: Financials, Calendar, WS, Payments & Warranty
- [x] Flyway `V6` (`calendar_events` DB-backed + `admin@vinfast.vn`), `V7` (chuyển tiền sang `NUMERIC(15,2)` VNĐ), `V9` (`payment_transactions`), `V10` (dọn xe/hóa đơn test + thêm 2 hóa đơn `PENDING` demo), `V11` (dọn `BK-2028-007..011`).
- [x] `FinancialService` tính toán curve thực tế từ DB; `AIPredictionService` đếm xe thực tế từ `VehicleRepository`.
- [x] `PaymentGatewayService` & `PaymentController`: VNPay HMAC-SHA512, MoMo/Stripe HMAC-SHA256, webhook idempotent, `PAYMENT_SANDBOX_MODE=true`.
- [x] `CustomerPortalController`: `/api/v1/portal/{warranty-lookup,preorder-lookup,appointments}`.
- [x] Hoàn thiện `AppointmentController`, `SupplyChainController`, `WarrantyPolicyController`, sửa lọc `status` trong `EvmClaimController`, thêm `WarrantyPolicy.CoverageType.BATTERY_AND_POWERTRAIN`.
- [x] STOMP WebSocket JWT `ChannelInterceptor` (`/ws`, `/ws/raw`).
- [x] Căn chỉnh RBAC chéo giữa 5 role trong `SecurityConfig` + endpoint an toàn `GET /api/v1/sc/claims/technicians`.

### Giai đoạn 4: Testing, CI/CD & Đóng gói MVP
- [x] Thêm `@Transactional` cô lập cho integration tests tránh bẩn DB.
- [x] Tạo GitHub Actions `.github/workflows/ci.yml` chạy `mvn -B test`.
- [x] Verified: `mvn -B test` PASS (`98/98` tests), `33/33` endpoints live `200 OK`, Docker stack healthy.
- [x] Cập nhật toàn bộ tài liệu (`README.md`, `AGENTS.md`, `GEMINI.md`, `MEMORY.md`, `CONTRIBUTING.md`, `CHANGELOG.md`, `docs/*`).

## Lộ trình Sau MVP (Production Hardening)
- [ ] Thay `PAYMENT_SANDBOX_MODE=true` bằng Merchant Key production (VNPay / MoMo / Stripe) qua HTTPS webhook.
- [ ] Tích hợp SMTP thật + lưu trữ object storage (S3 / MinIO) cho file đính kèm `ClaimAttachment`.
- [ ] Nối MQTT/IoT telemetry thực tế từ thiết bị xe thay vì snapshot/simulator.
