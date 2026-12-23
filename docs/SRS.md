# Tài liệu Đặc tả Yêu cầu Phần mềm (SRS) — VinFast-BE

**Phiên bản:** 1.0.0 (MVP Verified)  
**Ngày cập nhật:** 2026-12-24  
**Repository:** [VinFast-BE](https://github.com/KaitoDeus/VinFast-BE)

---

## 1. Tổng quan & Phân vai (`UserRole`)

`VinFast-BE` cung cấp REST API và STOMP WebSocket cho cả hai phân hệ: **Quản lý Bảo hành & Trung tâm Dịch vụ** và **Vận hành Đội xe, Đặt cọc B2C, Thanh toán Trực tuyến & Cổng Khách hàng**.

| Vai trò | Quyền hạn chính (đã verify RBAC 5 role) |
| :--- | :--- |
| `ADMIN` / `SUPER_ADMIN` | Toàn quyền hệ thống (`/api/v1/admin/**`, reports, preorders, financials, warranty, fleet). |
| `EVM_STAFF` | Danh mục phụ tùng (`/evm/parts`), điều phối kho (`/evm/allocations`), chiến dịch (`/evm/campaigns`), chính sách (`/warranty-policies`), duyệt/từ chối claim (`/evm/claims`), xem tồn kho SC (`GET /sc/inventory`). |
| `SC_STAFF` | Tiếp nhận xe/khách hàng, tạo/gửi/phân công claim (`/sc/claims`, `GET /sc/claims/technicians`), quản lý kho SC (`/sc/inventory`), xem danh mục phụ tùng & phân bổ (`GET /evm/parts`, `GET /evm/allocations`), quản lý booking. |
| `SC_TECHNICIAN` | Xem claim được giao (`GET /sc/claims/**`), cập nhật linh kiện xe, hoàn tất sửa chữa (`POST /sc/claims/{id}/complete`), tra cứu xe & trạm sạc. |
| `CLIENT` | Tra cứu bảo hành/đặt cọc công khai (`/api/v1/portal/**`), đặt lịch bảo dưỡng, xem/quản lý booking cá nhân, thanh toán hóa đơn online, cập nhật hồ sơ cá nhân (`/auth/me`). |

---

## 2. Kiến trúc & Luồng Nghiệp vụ

```mermaid
flowchart TB
    FE["VinFast-FE (Next.js 16.5.3)"] -->|"REST /api/v1/** (JWT Bearer)"| SEC["SecurityConfig + JwtAuthenticationFilter"]
    FE <-->|"STOMP /ws, /ws/raw (JWT ChannelInterceptor)"| WS["WebSocketConfig + Chat/Telemetry"]
    GW["VNPay / MoMo / Stripe Webhooks"] -->|"HMAC-SHA512 / SHA256"| PAY["PaymentGatewayService"]

    subgraph Infra["Hạ tầng Cross-Cutting"]
        SEC --> EXC["GlobalExceptionHandler"]
        AOP["AuditAspect (@Auditable)"] --> AUDIT["AuditLogService"]
        MAIL["Mailpit SMTP (OTP & PreOrder HTML)"]
        FS["FileStorageService (ClaimAttachment)"]
    end

    subgraph Modules["Domain Modules (18 modules)"]
        W["Warranty: claim, campaign, policy, appointment, inventory, supply-chain, customer, analytics, audit"]
        F["Fleet & B2C: preorder, payment, portal, booking, calendar, client, driver, financial, telemetry, chat, user, vehicle"]
    end

    SEC --> W
    SEC --> F
    W --> DB[("PostgreSQL 16 + Flyway V1–V11")]
    F --> DB
    PAY --> DB
```

### Vòng đời `WarrantyClaim`
```mermaid
stateDiagram-v2
    [*] --> DRAFT: SC_STAFF tạo claim
    DRAFT --> SUBMITTED: POST /sc/claims/{id}/submit
    SUBMITTED --> UNDER_REVIEW: EVM_STAFF tiếp nhận
    UNDER_REVIEW --> APPROVED: POST /evm/claims/{id}/approve
    UNDER_REVIEW --> REJECTED: POST /evm/claims/{id}/reject
    APPROVED --> IN_PROGRESS: Assign KTV / xử lý
    IN_PROGRESS --> COMPLETED: POST /sc/claims/{id}/complete
    REJECTED --> [*]
    COMPLETED --> [*]
```

### Luồng Thanh toán Trực tuyến & Webhook Idempotent
```mermaid
sequenceDiagram
    actor User as Người dùng
    participant FE as VinFast-FE
    participant BE as PaymentController
    participant SVC as PaymentGatewayService

    User->>FE: Chọn VNPay / MoMo / Stripe
    FE->>BE: POST /api/v1/payments/checkout
    BE->>SVC: Tạo PaymentTransaction (PENDING) + ký HMAC
    SVC-->>FE: paymentUrl (Sandbox / Gateway)
    User->>FE: Xác nhận thanh toán
    FE->>BE: Webhook / Sandbox callback (HMAC verify)
    SVC->>SVC: Kiểm tra idempotency + cập nhật Invoice PAID / PreOrder CONFIRMED
```

---

## 3. Yêu cầu Chức năng (Tất cả đã triển khai)
- **FR-01 (Auth & Profile):** Login, Register, Logout, Refresh token, Forgot/Reset OTP qua Mailpit HTML email, `GET/PUT /auth/me`, `POST /auth/me/password`.
- **FR-02 (B2C PreOrder & Portal):** `POST /api/v1/preorders` (không lộ mật khẩu), `POST /api/v1/preorders/{id}/convert` sang `Booking`, public `/api/v1/portal/{warranty-lookup,preorder-lookup,appointments}`.
- **FR-03 (Fleet & Financials):** CRUD `Vehicles` (đa hãng, biển số & ảnh thật), `Bookings`, `Clients`, `Drivers`, `CalendarEvents` (DB-backed), `Invoices`, `Expenses` (tiền tệ VNĐ `NUMERIC(15,2)`).
- **FR-04 (Online Payments):** VNPay (HMAC-SHA512), MoMo/Stripe (HMAC-SHA256), `PAYMENT_SANDBOX_MODE=true` local checkout & lịch sử giao dịch.
- **FR-05 (Warranty & Supply Chain):** `Claims` + `Attachments`, `Technicians` safe list, `Parts`, `Inventory`, `PartAllocations`, `ServiceCampaigns`, `WarrantyPolicies`, `Appointments`.
- **FR-06 (Realtime, AI & Audit):** STOMP `/topic/telemetry/fleet` & `/topic/messages.{id}`, AI Failure Prediction, Reports CSV data API, `@Auditable` Audit Logs.

## 4. Yêu cầu Phi chức năng (Verified)
- `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`, Flyway `V1`–`V11`.
- Java `25` LTS + Spring Boot `3.5.5`, `0` javac deprecation warnings.
- `mvn -B test` PASS (`98/98` tests trong Docker PostgreSQL `16`), GitHub Actions CI tự động chạy mỗi PR/push.
