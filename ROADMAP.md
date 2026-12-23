# Roadmap Phát triển MVP 2 Tháng (56 Ngày) — VinFast-BE

**Ngày bắt đầu:** `2026-12-23` (Ngày 1)  
**Ngày hoàn thành mục tiêu (MVP v1.0):** `2027-02-16` (Ngày 56)  
**Repository:** `VinFast-BE` (`com.vinfast:vinfast-be`)

---

## Bảng Tiến độ Tổng quan

| Giai đoạn | Thời gian | Trạng thái | Tỷ lệ |
| :--- | :--- | :--- | :--- |
| Giai đoạn 1: Chuẩn hóa Nền tảng & Bảo mật | Ngày 1 – Ngày 14 (`2026-12-23` → `2027-01-05`) | Đang thực hiện | 2.5/14 ngày |
| Giai đoạn 2: Hỗ trợ Tích hợp Auth & Fleet Core | Ngày 15 – Ngày 28 (`2027-01-06` → `2027-01-19`) | Chưa bắt đầu | 0/14 ngày |
| Giai đoạn 3: Financials, Calendar, WS & Warranty | Ngày 29 – Ngày 42 (`2027-01-20` → `2027-02-02`) | Chưa bắt đầu | 0/14 ngày |
| Giai đoạn 4: Testing, Performance & Đóng gói MVP | Ngày 43 – Ngày 56 (`2027-02-03` → `2027-02-16`) | Chưa bắt đầu | 0/14 ngày |

---

## Mẫu Báo cáo Tiến độ Hàng ngày (Daily Report Template)

> Copy mẫu dưới đây để chốt báo cáo cuối mỗi ngày làm việc:

```markdown
### Báo cáo Ngày <X> (<YYYY-MM-DD>) - VinFast-BE
- **Đã hoàn thành:**
  - ...
- **Đang thực hiện / Dở dang:**
  - ...
- **Vướng mắc (Blockers):** Không / ...
- **Kiểm thử (`mvn test`):** Pass / Fail (<chi tiết>)
- **Git Push (`origin/main`):** Commit `<hash>`
```

---

## Giai đoạn 1: Chuẩn hóa Nền tảng & Bảo mật (Ngày 1 – Ngày 14)

### Tuần 1 (`2026-12-23` → `2026-12-29`)
- **Ngày 1 (`2026-12-23`):**
  - [x] Khảo sát toàn bộ codebase, lập SRS (`docs/SRS.md`), cài Agent Skills và GitHub Actions Bots.
  - [x] Refactor package `com.oem.evwarranty` → `com.vinfast` và xóa tên cũ (`EV-WARRANTY`, `OEM`, `ev-platform`).
- **Ngày 2 (`2026-12-24`):**
  - [ ] Cài/kiểm tra JDK 21, Maven, PostgreSQL local; chạy `mvn test` làm baseline sau khi đổi package `com.vinfast`. *(Máy hiện chưa có `java`, `mvn`, PostgreSQL trên `PATH`)*
  - [x] Loại bỏ dependency `spring-boot-starter-mail` bị khai báo trùng trong `pom.xml`.
- **Ngày 3 (`2026-12-25`):**
  - [x] Đồng bộ cấu hình JWT giữa `.env.example` (`JWT_SECRET_KEY`, `JWT_EXPIRATION_MS`, `JWT_REFRESH_EXPIRATION_MS`) và `JwtTokenProvider` (`app.jwt.secret`, `app.jwt.expiration-ms`) qua `application.properties`; xóa fallback tên cũ `EVWarrantySystem`.
  - [x] Viết unit test `JwtTokenProviderTest.java` kiểm tra generate, validate, expired & malformed token. *(Chờ bật Docker Desktop để chạy `mvn test`)*
- **Ngày 4 (`2026-12-26`):**
  - [ ] Sửa toàn bộ chuỗi tiếng Việt bị lỗi encoding (mojibake) trong `FailurePredictionServiceImpl.java`.
  - [ ] Rà soát encoding UTF-8 cho các template email trong `PreOrderService.java`.
- **Ngày 5 (`2026-12-27`):**
  - [ ] Kiểm tra đồng bộ giữa Flyway (`V1`–`V5`) và các JPA `@Entity`; tạo `V6__schema_alignment.sql` nếu có sai lệch cột.
  - [ ] Chuyển `spring.jpa.hibernate.ddl-auto` mặc định từ `update` sang `validate`.
- **Ngày 6 (`2026-12-28`):**
  - [ ] Dọn `DataSeeder.java` tránh xung đột dữ liệu với Flyway `V1` khi khởi động lại DB sạch.
  - [ ] Chạy full `mvn test` trên PostgreSQL sạch và cập nhật `MEMORY.md`.
- **Ngày 7 (`2026-12-29`) — Review Tuần 1:**
  - [ ] Rà soát toàn bộ PR/commit Tuần 1, chốt checklist Tuần 1 và viết Daily/Weekly Report.

### Tuần 2 (`2026-12-30` → `2027-01-05`)
- **Ngày 8 (`2026-12-30`):**
  - [ ] Sửa `AuthService.registerUser` không gán trùng prefix `"ROLE_"` khi `CustomUserDetailsService` đã tự thêm `"ROLE_"`.
  - [ ] Cập nhật `AuthIntegrationTest` kiểm tra role `CLIENT` / `DRIVER` / `SC_STAFF`.
- **Ngày 9 (`2026-12-31`):**
  - [ ] Hoàn thiện gửi email OTP thực tế trong `AuthService.sendPasswordResetOtp` qua `JavaMailSender`.
  - [ ] Bổ sung endpoint `POST /api/v1/auth/refresh` sử dụng `RefreshTokenRepository`.
- **Ngày 10 (`2027-01-01`):**
  - [ ] Loại bỏ `temporaryPassword` khỏi response công khai của `POST /api/v1/preorders` (chỉ gửi qua email).
  - [ ] Cập nhật `PreOrderIntegrationTest` xác nhận không lộ mật khẩu trong JSON.
- **Ngày 11 (`2027-01-02`):**
  - [ ] Bổ sung `@PreAuthorize` cho `CalendarController`, `TelemetryController`, `ReportsRestController`, `PredictionController`, `DashboardController`.
  - [ ] Kiểm tra cấu hình CORS trong `SecurityConfig` cho phép cấu hình `APP_CORS_ORIGINS` qua env.
- **Ngày 12 (`2027-01-03`):**
  - [ ] Chuẩn hóa `GlobalExceptionHandler` và `SecurityConfig` authentication/access-denied handlers trả về đúng cấu trúc `ApiResponse<Void>`.
- **Ngày 13 (`2027-01-04`):**
  - [ ] Chuẩn hóa các controller Warranty/Admin cũ đang trả raw JPA entity sang DTO + `ApiResponse<T>` + `ApiPagination` (1-based).
  - [ ] Cập nhật `OpenApiConfig` dùng Bearer JWT scheme và sửa group paths thành `/api/v1/**`.
- **Ngày 14 (`2027-01-05`) — Review Tuần 2:**
  - [ ] Chạy toàn bộ `mvn test` + kiểm tra Swagger UI (`/swagger-ui/index.html`) với Bearer JWT, chốt Giai đoạn 1.

---

## Giai đoạn 2: Hỗ trợ Tích hợp Auth & Fleet Core (Ngày 15 – Ngày 28)

### Tuần 3 (`2027-01-06` → `2027-01-12`)
- **Ngày 15 (`2027-01-06`):**
  - [ ] Kiểm thử tích hợp `POST /api/v1/auth/login`, `/register`, `/me`, `/logout` với `VinFast-FE` local.
- **Ngày 16 (`2027-01-07`):**
  - [ ] Kiểm thử tích hợp `POST /api/v1/auth/forgot-password` & `/reset-password` (OTP 6 số) với `VinFast-FE`.
- **Ngày 17 (`2027-01-08`):**
  - [ ] Kiểm thử tích hợp `POST /api/v1/preorders` từ Landing Page `/` của `VinFast-FE`, xác nhận email gửi thành công.
- **Ngày 18 (`2027-01-09`):**
  - [ ] Bổ sung API `GET /api/v1/preorders` (phân trang, lọc theo status) cho Admin/Dispatcher quản lý đơn đặt cọc.
- **Ngày 19 (`2027-01-10`):**
  - [ ] Hoàn thiện `UserService` cho phép cập nhật profile và đổi mật khẩu người dùng đang đăng nhập.
- **Ngày 20 (`2027-01-11`):**
  - [ ] Viết integration tests bổ sung cho token refresh, hết hạn JWT và phân quyền 401/403.
- **Ngày 21 (`2027-01-12`) — Review Tuần 3:**
  - [ ] Chạy `mvn test`, rà soát log lỗi CORS/Auth khi nối FE, chốt báo cáo Tuần 3.

### Tuần 4 (`2027-01-13` → `2027-01-19`)
- **Ngày 22 (`2027-01-13`):**
  - [ ] Chuẩn hóa `BookingController` & `BookingMapper` (xóa fallback placeholder cứng, trả đầy đủ thông tin xe & khách hàng).
- **Ngày 23 (`2027-01-14`):**
  - [ ] Chuẩn hóa `VehicleRestController` & `VehicleMapper` (hỗ trợ filter theo status/type, phân trang `ApiPagination`).
- **Ngày 24 (`2027-01-15`):**
  - [ ] Chuẩn hóa `ClientService` & `ClientController` (loại bỏ dữ liệu placeholder, validate SĐT/email).
- **Ngày 25 (`2027-01-16`):**
  - [ ] Chuẩn hóa `DriverService` & `DriverController` (gán/gỡ xe cho tài xế, cập nhật `DriverDutyStatus`).
- **Ngày 26 (`2027-01-17`):**
  - [ ] Đồng bộ `DataSeeder` (dữ liệu mẫu xe VinFast, tiền tệ VND) khớp với UI `VinFast-FE`.
- **Ngày 27 (`2027-01-18`):**
  - [ ] Kiểm thử chéo toàn bộ CRUD Fleet (`bookings`, `vehicles`, `clients`, `drivers`) giữa FE và BE.
- **Ngày 28 (`2027-01-19`) — Review Tuần 4:**
  - [ ] Chạy `mvn test`, chốt hoàn thành Giai đoạn 2.

---

## Giai đoạn 3: Financials, Calendar, WS & Warranty (Ngày 29 – Ngày 42)

### Tuần 5 (`2027-01-20` → `2027-01-26`)
- **Ngày 29 (`2027-01-20`):**
  - [ ] Thay dữ liệu curve giả lập trong `FinancialService.getFinancialOverview` bằng query tổng hợp thật từ `InvoiceRepository` & `ExpenseRepository`.
- **Ngày 30 (`2027-01-21`):**
  - [ ] Tạo Flyway migration `V7__calendar_events.sql` và entity `CalendarEvent` thay cho `CopyOnWriteArrayList` in-memory trong `CalendarService`.
- **Ngày 31 (`2027-01-22`):**
  - [ ] Kiểm thử `InvoiceController` (`PATCH /{id}/pay`) và `ExpenseController` (`GET`, `POST`) với dữ liệu VND.
- **Ngày 32 (`2027-01-23`):**
  - [ ] Xác nhận `TelemetryService` & `TelemetryMapper` broadcast chính xác lên `/topic/telemetry/fleet` qua STOMP.
- **Ngày 33 (`2027-01-24`):**
  - [ ] Kiểm thử `ChatWebSocketController` (`/app/chat.sendMessage` → `/topic/messages.{id}`) và lưu lịch sử `ChatMessage`.
- **Ngày 34 (`2027-01-25`):**
  - [ ] Bổ sung JWT authentication handshake cho WebSocket STOMP (`ChannelInterceptor`).
- **Ngày 35 (`2027-01-26`) — Review Tuần 5:**
  - [ ] Chạy `mvn test` (gồm `FinancialIntegrationTest`, `CalendarIntegrationTest`, `TelemetryIntegrationTest`, `ChatIntegrationTest`).

### Tuần 6 (`2027-01-27` → `2027-02-02`)
- **Ngày 36 (`2027-01-27`):**
  - [ ] Sửa `EvmClaimController.list` xử lý đúng tham số lọc `status` thay vì trả `findAll`.
- **Ngày 37 (`2027-01-28`):**
  - [ ] Bổ sung REST endpoints còn thiếu cho `AppointmentService` (`/api/v1/sc/appointments`) và `WarrantyPolicy` (`/api/v1/warranty-policies`).
- **Ngày 38 (`2027-01-29`):**
  - [ ] Sửa `AIPredictionService.calculateModelRiskScore` thay giá trị hardcode `1000` bằng đếm thực tế từ `VehicleRepository`.
- **Ngày 39 (`2027-01-30`):**
  - [ ] Kiểm thử luồng Upload/Download `ClaimAttachment` qua `FileStorageService` với quyền `SC_STAFF` / `EVM_STAFF`.
- **Ngày 40 (`2027-01-31`):**
  - [ ] Kiểm thử luồng `ServiceCampaign` (`create` → `activate` → `complete`) và trừ kho `InventoryService`.
- **Ngày 41 (`2027-02-01`):**
  - [ ] Rà soát `AuditAspect` & `AuditLogRestController` đảm bảo mọi thao tác quan trọng đều ghi log.
- **Ngày 42 (`2027-02-02`) — Review Tuần 6:**
  - [ ] Chạy full `mvn test`, xác nhận toàn bộ API Warranty sẵn sàng cho FE, chốt Giai đoạn 3.

---

## Giai đoạn 4: Testing, Performance & Đóng gói MVP (Ngày 43 – Ngày 56)

### Tuần 7 (`2027-02-03` → `2027-02-09`)
- **Ngày 43 (`2027-02-03`):**
  - [ ] Tạo Flyway migration bổ sung index PostgreSQL cho `telemetry_logs`, `warranty_claims`, `bookings`, `audit_logs`.
- **Ngày 44 (`2027-02-04`):**
  - [ ] Kiểm tra cấu hình `CacheConfig` (`@CacheEvict` khi cập nhật xe/trạm sạc/tài chính).
- **Ngày 45 (`2027-02-05`):**
  - [ ] Rà soát N+1 query trên các repository chính (`BookingRepository`, `WarrantyClaimRepository`).
- **Ngày 46 (`2027-02-06`):**
  - [ ] Bổ sung test coverage cho các edge cases mới sửa ở Tuần 1–6.
- **Ngày 47 (`2027-02-07`):**
  - [ ] Kiểm tra bảo mật (OWASP checklist: SQLi, path traversal, JWT expiry, rate limit cơ bản).
- **Ngày 48 (`2027-02-08`):**
  - [ ] Cập nhật toàn bộ `docs/SRS.md` và Swagger docs khớp 100% endpoint thực tế.
- **Ngày 49 (`2027-02-09`) — Review Tuần 7:**
  - [ ] Chạy full test suite + load test cơ bản, chốt báo cáo Tuần 7.

### Tuần 8 (`2027-02-10` → `2027-02-16`)
- **Ngày 50 (`2027-02-10`):**
  - [ ] Viết `Dockerfile` multi-stage (Maven build + Eclipse Temurin 21 JRE) và `.dockerignore`.
- **Ngày 51 (`2027-02-11`):**
  - [ ] Viết `docker-compose.yml` chạy đồng bộ PostgreSQL + `VinFast-BE` + `VinFast-FE` với healthcheck.
- **Ngày 52 (`2027-02-12`):**
  - [ ] Cập nhật GitHub Actions CI chạy full `mvn test` với PostgreSQL service container.
- **Ngày 53 (`2027-02-13`):**
  - [ ] Deploy thử nghiệm lên môi trường Staging và kiểm tra Actuator `/actuator/health`.
- **Ngày 54 (`2027-02-14`):**
  - [ ] Thực hiện UAT End-to-End cùng `VinFast-FE` và sửa các bug P0/P1 phát sinh.
- **Ngày 55 (`2027-02-15`):**
  - [ ] Freeze code, rà soát lại `README.md`, `MEMORY.md`, `.env.example`.
- **Ngày 56 (`2027-02-16`) — Release MVP v1.0:**
  - [ ] Tag release `v1.0.0`, chốt báo cáo tổng kết MVP 56 ngày.
