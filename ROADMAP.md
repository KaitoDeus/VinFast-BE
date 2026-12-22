# Roadmap Phát triển MVP 2 Tháng — VinFast-BE (`vinfast-ev-platform`)

**Mục tiêu:** Đưa hệ thống Backend `VinFast-BE` đạt chuẩn **MVP v1.0** sẵn sàng tích hợp toàn diện với `VinFast-FE` và triển khai thực tế trên PostgreSQL trong vòng **8 tuần**.

---

## Tổng quan Tiến độ 8 Tuần

```mermaid
flowchart LR
    W1["Tuần 1: Stabilize & Flyway"] --> W2["Tuần 2: Security & API Contract"]
    W2 --> W3["Tuần 3: Auth & Pre-order Live"]
    W3 --> W4["Tuần 4: Fleet CRUD APIs"]
    W4 --> W5["Tuần 5: Financials, Calendar & WS"]
    W5 --> W6["Tuần 6: Warranty Support"]
    W6 --> W7["Tuần 7: Testing & DB Tuning"]
    W7 --> W8["Tuần 8: Docker & UAT MVP"]
```

---

## Chi tiết theo Giai đoạn

### Giai đoạn 1 (Tuần 1–2): Chuẩn hóa Nền tảng & Vá Lỗ hổng Bảo mật

#### Tuần 1 — Cấu hình, Migration & Encoding
- [x] Refactor package `com.oem.evwarranty` → `com.vinfast.evplatform` và đổi tên `VinFastApplication`.
- [ ] Đồng bộ cấu hình JWT giữa `.env.example` (`JWT_SECRET_KEY`, `JWT_EXPIRATION_MS`) và `JwtTokenProvider` (`app.jwt.secret`, `app.jwt.expiration-ms`).
- [ ] Loại bỏ dependency `spring-boot-starter-mail` bị trùng trong `pom.xml`.
- [ ] Sửa lỗi encoding tiếng Việt (mojibake) trong `FailurePredictionServiceImpl.java`.
- [ ] Chuyển `spring.jpa.hibernate.ddl-auto` từ `update` sang `validate` để Flyway (`V1`–`V5`+) quản lý schema độc lập.

#### Tuần 2 — Bảo mật & Đồng nhất API Contract
- [ ] Sửa `AuthService.registerUser` tránh gán trùng prefix `"ROLE_ROLE_CLIENT"`; bổ sung gửi mail OTP thực tế cho `sendPasswordResetOtp`; thêm endpoint `POST /api/v1/auth/refresh`.
- [ ] Loại bỏ `temporaryPassword` khỏi response công khai của `POST /api/v1/preorders`.
- [ ] Bổ sung `@PreAuthorize` cho `CalendarController`, `TelemetryController`, `ReportsRestController`, `PredictionController`, `DashboardController`.
- [ ] Chuẩn hóa `GlobalExceptionHandler` và các controller Warranty/Admin về chung `ApiResponse<T>` + `ApiPagination` (1-based).
- [ ] Cập nhật `OpenApiConfig` sang Bearer JWT và sửa group path `/api/v1/**`.

---

### Giai đoạn 2 (Tuần 3–4): Hỗ trợ Tích hợp Lõi Frontend ↔ Backend

#### Tuần 3 — Auth & Pre-order Flow
- [ ] Kiểm thử chéo CORS (`SecurityConfig`) với `VinFast-FE` (thu hẹp `*` về domain cấu hình qua biến môi trường).
- [ ] Xác nhận luồng `POST /api/v1/auth/login`, `/register`, `/forgot-password`, `/me` và `POST /api/v1/preorders` chạy E2E với FE.

#### Tuần 4 — Fleet Core APIs
- [ ] Bổ sung filter/pagination chuẩn `ApiPagination` cho `/api/v1/bookings`, `/api/v1/vehicles`, `/api/v1/clients`, `/api/v1/drivers`.
- [ ] Thay thế các fallback placeholder trong `BookingMapper`, `ClientService`, `DriverService`, `TelemetryMapper` bằng dữ liệu thật hoặc validation rõ ràng.

---

### Giai đoạn 3 (Tuần 5–6): Hoàn thiện Nghiệp vụ Nâng cao & Realtime

#### Tuần 5 — Tài chính, Lịch trình & WebSocket STOMP
- [ ] Thay thế curve dữ liệu giả lập trong `FinancialService.getFinancialOverview` bằng truy vấn tổng hợp từ `Invoice` & `Expense`.
- [ ] Chuyển `CalendarService.manualEvents` từ `CopyOnWriteArrayList` (in-memory) sang bảng PostgreSQL (Flyway `V6`).
- [ ] Kiểm thử tải STOMP WebSocket cho `/topic/telemetry/fleet` và `/topic/messages.{id}`.

#### Tuần 6 — Hoàn thiện API Phân hệ Warranty & AI
- [ ] Sửa `EvmClaimController.list` xử lý đúng tham số lọc `status`.
- [ ] Bổ sung controller còn thiếu cho `AppointmentService`, `SupplyChainService`, `WarrantyPolicyRepository` nếu cần cho UI Warranty.
- [ ] Thay giá trị hardcode `totalVehiclesOfModel = 1000` trong `AIPredictionService` bằng query thực tế từ `VehicleRepository`.

---

### Giai đoạn 4 (Tuần 7–8): Kiểm thử, Tối ưu & Đóng gói MVP

#### Tuần 7 — Testing & Database Optimization
- [ ] Đảm bảo toàn bộ unit & integration tests (`mvn test`) đạt 100% pass.
- [ ] Đánh index PostgreSQL cho các truy vấn thường xuyên (`telemetry_logs`, `warranty_claims`, `bookings`, `audit_logs`).

#### Tuần 8 — Dockerize, CI/CD & Phát hành MVP v1.0
- [ ] Hoàn thiện `Dockerfile` multi-stage (JDK 21) và cấu hình `docker-compose` với PostgreSQL + `VinFast-FE`.
- [ ] UAT theo [docs/SRS.md](docs/SRS.md) và phát hành tag `v1.0.0`.
