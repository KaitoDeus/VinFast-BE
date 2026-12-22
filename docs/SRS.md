# Tài liệu Đặc tả Yêu cầu Phần mềm (SRS) — VinFast-BE
## Hệ thống Quản lý Bảo hành Xe điện & Vận hành Đội xe (`vinfast-ev-platform`)

**Phiên bản:** 1.0.0  
**Ngày cập nhật:** 2026-12-23  
**Vai trò biên soạn:** Senior Business Analyst  
**Phạm vi:** Repository [VinFast-BE](https://github.com/KaitoDeus/VinFast-BE)

---

## 1. Giới thiệu & Bối cảnh Hệ thống

### 1.1 Mục đích
Tài liệu đặc tả yêu cầu phần mềm cho Backend `VinFast-BE` theo hướng **As-Is (Hiện trạng code)** và **To-Be (Chuẩn hóa & Tích hợp với VinFast-FE)**. Backend hiện phục vụ đồng thời 2 phân hệ nghiệp vụ:
1. **EV Warranty & Service Center:** Quản lý bảo hành từ hãng (VinFast/EVM) đến Trung tâm dịch vụ (SC), kho linh kiện, chiến dịch dịch vụ, dự đoán lỗi AI và nhật ký kiểm toán.
2. **EV Fleet, Rental & B2C Pre-order:** API phục vụ Landing Page đặt cọc (`PreOrder`) và Dashboard vận hành đội xe (`Booking`, `Calendar`, `Client`, `Driver`, `Financial`, `Telemetry`, `Chat`).

### 1.2 Bảng phân vai Người dùng (`UserRole`)

| Vai trò | Phân hệ | Quyền hạn chính |
| :--- | :--- | :--- |
| `SUPER_ADMIN` / `ADMIN` | Toàn hệ thống | Quản trị user, chiến dịch, claims, xe, khách hàng, phụ tùng, audit logs (`/api/v1/admin/**`). |
| `EVM_STAFF` | Warranty (Hãng) | Quản lý phụ tùng gốc (`/api/v1/evm/parts`), chiến dịch (`/api/v1/evm/campaigns`), duyệt/từ chối claim (`/api/v1/evm/claims`). |
| `SC_STAFF` | Warranty (SC) | Tiếp nhận khách hàng/xe, tạo & gửi claim (`/api/v1/sc/claims`), quản lý kho SC (`/api/v1/sc/inventory`). |
| `SC_TECHNICIAN` | Warranty (SC) | Nhận phân công sửa chữa, cập nhật linh kiện xe, hoàn tất claim (`/api/v1/sctech/**`). |
| `FLEET_MANAGER` | Fleet & Rental | Theo dõi tổng quan tài chính, doanh thu, chi phí và đội xe. |
| `DISPATCHER` | Fleet & Rental | Điều phối booking, gán tài xế, quản lý lịch trình và theo dõi GPS. |
| `DRIVER` | Fleet & Rental | Cập nhật trạng thái trực (`DriverDutyStatus`), xem lịch và chat. |
| `CLIENT` | B2C & Rental | Đặt cọc xe (`PreOrder`), đặt thuê xe (`Booking`) và thanh toán hóa đơn (`Invoice`). |

---

## 2. Kiến trúc & Luồng Nghiệp vụ (Diagrams)

### 2.1 Kiến trúc Backend (`VinFast-BE`)

```mermaid
flowchart TB
    FE["Client / VinFast-FE"] -->|"HTTPS REST (/api/v1/**)"| SEC["SecurityConfig + JwtAuthenticationFilter"]
    FE <-->|"STOMP WebSocket (/ws, /ws/raw)"| WS["WebSocketConfig + ChatWebSocketController"]

    subgraph Core["Common Layer"]
        SEC --> EXC["GlobalExceptionHandler"]
        AOP["AuditAspect (@Auditable)"] --> AUDIT["AuditLogService"]
        CACHE["ConcurrentMapCacheManager"]
        FS["FileStorageService (uploads/attachments)"]
    end

    subgraph Domains["16 Domain Modules"]
        WARR["Warranty: claim, campaign, customer, inventory, vehicle, analytics, audit"]
        FLEET["Fleet & B2C: booking, calendar, client, driver, financial, preorder, telemetry, chat, user"]
    end

    SEC --> WARR
    SEC --> FLEET
    WARR --> DB[("PostgreSQL + Flyway V1-V5")]
    FLEET --> DB
    WARR --> FS
    FLEET --> CACHE
```

### 2.2 Vòng đời Yêu cầu Bảo hành (`WarrantyClaim`)

```mermaid
stateDiagram-v2
    [*] --> DRAFT: SC_STAFF tạo claim
    DRAFT --> SUBMITTED: SC_STAFF gửi yêu cầu (/submit)
    SUBMITTED --> UNDER_REVIEW: EVM_STAFF tiếp nhận
    UNDER_REVIEW --> APPROVED: EVM_STAFF duyệt (/approve)
    UNDER_REVIEW --> REJECTED: EVM_STAFF từ chối (/reject)
    APPROVED --> ASSIGNED: Phân công kỹ thuật viên (/assign)
    ASSIGNED --> IN_PROGRESS: SC_TECHNICIAN xử lý
    IN_PROGRESS --> COMPLETED: Hoàn tất sửa chữa (/complete)
    REJECTED --> [*]
    COMPLETED --> [*]
```

### 2.3 Luồng B2C Pre-order & Auto-Provisioning (`To-Be`)

```mermaid
sequenceDiagram
    actor Guest as Khách hàng
    participant API as PreOrderController
    participant SVC as PreOrderService
    participant DB as PostgreSQL
    participant Mail as JavaMailSender (Async)

    Guest->>API: POST /api/v1/preorders
    API->>SVC: createPreOrder(dto)
    SVC->>DB: Lưu PreOrder (PENDING)
    alt Email chưa có tài khoản
        SVC->>DB: Tạo User (CLIENT) + ClientProfile
    end
    SVC-->>Mail: Gửi email xác nhận bất đồng bộ
    SVC-->>API: Trả PreOrderDTO (không trả temporaryPassword)
    API-->>Guest: 201 Created (ApiResponse<PreOrderDTO>)
```

### 2.4 Vòng đời Đặt xe (`BookingStatus`)

```mermaid
stateDiagram-v2
    [*] --> PENDING: Tạo Booking
    PENDING --> CONFIRMED: Xác nhận đơn
    PENDING --> CANCELLED: Hủy đơn
    CONFIRMED --> IN_PROGRESS: Bàn giao xe
    IN_PROGRESS --> COMPLETED: Hoàn tất & Sinh Invoice
    COMPLETED --> [*]
    CANCELLED --> [*]
```

### 2.5 Sơ đồ Thực thể Liên kết (ERD Cốt lõi)

```mermaid
erDiagram
    USERS ||--o| CLIENT_PROFILES : "1:1"
    USERS ||--o| DRIVER_PROFILES : "1:1"
    USERS ||--o{ PRE_ORDERS : "places"
    USERS ||--o{ AUDIT_LOGS : "triggers"

    VEHICLES ||--o{ VEHICLE_PARTS : "contains"
    PARTS ||--o{ VEHICLE_PARTS : "installed_as"
    PARTS ||--o{ INVENTORY : "stocked_in"
    VEHICLES ||--o{ TELEMETRY_LOGS : "emits"

    CUSTOMERS ||--o{ WARRANTY_CLAIMS : "owns"
    VEHICLES ||--o{ WARRANTY_CLAIMS : "subject_of"
    WARRANTY_CLAIMS ||--o{ CLAIM_ATTACHMENTS : "has"
    WARRANTY_CLAIMS ||--o{ PART_ALLOCATIONS : "uses"

    CLIENT_PROFILES ||--o{ BOOKINGS : "books"
    VEHICLES ||--o{ BOOKINGS : "assigned_to"
    DRIVER_PROFILES ||--o{ BOOKINGS : "drives"
    BOOKINGS ||--o| INVOICES : "generates"
```

---

## 3. Yêu cầu Chức năng (Functional Requirements)

### 3.1 Phân hệ Warranty & Service Center
- **FR-W01 (Vehicle & Parts):** CRUD xe, tìm kiếm, cập nhật số km, kiểm tra bảo hành và linh kiện gắn trên xe (`/api/v1/vehicles`, `/api/v1/sc/vehicles`, `/api/v1/sc/vehicles/{vehicleId}/parts`).
- **FR-W02 (Parts & Inventory):** Quản lý danh mục linh kiện (`/api/v1/evm/parts`) và tồn kho Service Center (`/api/v1/sc/inventory`).
- **FR-W03 (Warranty Claims & Attachments):** Tạo/cập nhật/submit/assign/complete claim (`/api/v1/sc/claims`), approve/reject (`/api/v1/evm/claims`), tải lên/xuống chứng từ (`/api/v1/claims/{claimId}/attachments`).
- **FR-W04 (Campaigns & Customers):** Quản lý chiến dịch triệu hồi/dịch vụ (`/api/v1/evm/campaigns`, `/api/v1/campaigns`) và khách hàng bảo hành (`/api/v1/sc/customers`).
- **FR-W05 (AI Analytics & Audit):** Dự đoán rủi ro hỏng hóc (`/api/v1/ai/predict/{vehicleId}`), báo cáo (`/api/v1/reports/*`, `/api/v1/dashboard`) và truy vấn audit log (`/api/v1/audit/*`).

### 3.2 Phân hệ Fleet, Rental & B2C Pre-order
- **FR-F01 (Auth & Admin):** Đăng nhập, đăng ký, quên mật khẩu OTP, `/me`, logout (`/api/v1/auth/*`) và quản trị (`/api/v1/admin/*`).
- **FR-F02 (PreOrder):** Đặt cọc công khai `POST /api/v1/preorders`, quản lý trạng thái đơn đặt cọc.
- **FR-F03 (Bookings, Clients, Drivers, Calendar):** Quản lý đặt xe (`/api/v1/bookings`), hồ sơ khách thuê (`/api/v1/clients`), tài xế (`/api/v1/drivers`) và lịch tổng hợp (`/api/v1/calendar/events`).
- **FR-F04 (Financials, Telemetry, Chat):** Hóa đơn & chi phí (`/api/v1/financials/overview`, `/api/v1/invoices`, `/api/v1/expenses`), GPS telemetry + trạm sạc (`/api/v1/tracking/*`, STOMP `/topic/telemetry/fleet`), và chat (`/api/v1/messages/*`, STOMP `/chat.sendMessage`).

---

## 4. Phân tích Gap Hiện trạng (As-Is) & Lộ trình Chuẩn hóa (To-Be)

1. **Lệch cấu hình JWT:** `.env.example` dùng `JWT_SECRET_KEY` / `JWT_EXPIRATION_MS`, nhưng `JwtTokenProvider` đọc `app.jwt.secret` / `app.jwt.expiration-ms` (chưa map trong `application.properties`).
2. **Hai chuẩn Response:** Fleet/B2C trả `ApiResponse<T>` (1-based), trong khi Warranty/Admin trả raw JPA entity (0-based) và `GlobalExceptionHandler` chưa đồng nhất về `ApiResponse`.
3. **Lỗ hổng Auth & Security:**
   - `POST /api/v1/preorders` (public) đang trả `temporaryPassword` trong response.
   - `AuthService.registerUser` gán `"ROLE_CLIENT"` trong khi `CustomUserDetailsService` tự thêm prefix `"ROLE_"`.
   - `AuthService.sendPasswordResetOtp` lưu OTP nhưng chưa gửi email; thiếu `/refresh` endpoint.
   - `CalendarController`, `TelemetryController`, `ReportsRestController`, `PredictionController`, `DashboardController` thiếu `@PreAuthorize`.
4. **OpenAPI & DDL:** `OpenApiConfig` dùng `basicAuth` và thiếu prefix `/api/v1`; `ddl-auto=update` chạy song song Flyway.
5. **Encoding & Stubs:** `FailurePredictionServiceImpl.java` có mojibake tiếng Việt; `EvmClaimController.list` bỏ qua param `status`; `CalendarService.manualEvents` lưu in-memory; `FinancialService` & `AIPredictionService` có dữ liệu giả lập.
