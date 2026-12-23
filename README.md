# VinFast-BE (`vinfast-be`)

Backend REST API & STOMP WebSocket cho hệ thống **VinFast** — kết hợp **Quản lý Bảo hành & Trung tâm Dịch vụ** với **Vận hành Đội xe, Đặt cọc B2C, Thanh toán Trực tuyến & Cổng Khách hàng**.

## Công nghệ chính
- **Runtime & Framework:** Java `25` LTS, Spring Boot `3.5.5` (`com.vinfast:vinfast-be`), Lombok `1.18.40`
- **Database & Migration:** PostgreSQL `16`, Flyway (`V1`–`V11`), `spring.jpa.hibernate.ddl-auto=validate`, `spring.jpa.open-in-view=false`
- **Security & Auth:** Spring Security, Stateless JWT (`jjwt` `0.12.3`), Refresh Token rotation, strict RBAC (`UserRole`), `DaoAuthenticationProvider` (Spring Boot 3.5 chuẩn, `0` deprecation warnings)
- **Payment Gateway:** VNPay (HMAC-SHA512), MoMo & Stripe (HMAC-SHA256), webhook idempotent, hỗ trợ `PAYMENT_SANDBOX_MODE=true` cho local demo
- **Email & Realtime:** Mailpit SMTP (HTML OTP & xác nhận đặt cọc), STOMP WebSocket (`/ws`, `/ws/raw`) có JWT `ChannelInterceptor`
- **Docs & Observability:** Springdoc OpenAPI `2.3.0` (Bearer JWT), AOP Audit (`@Auditable`), Spring Cache, Spring Boot Actuator, GitHub Actions CI (`.github/workflows/ci.yml`)

## Cấu trúc Thư mục
```text
VinFast-BE/
├── src/main/java/com/vinfast/
│   ├── VinFastApplication.java   # Bootstrap + @EnableSpringDataWebSupport(VIA_DTO)
│   ├── common/                   # Config (Security, JWT, WebSocket, Cache, OpenAPI), ApiResponse/ApiPagination, AOP Audit, Exceptions
│   └── domain/                   # Domain modules: analytics, audit, booking, calendar, campaign, chat, claim, client, customer, driver, financial, inventory, payment, portal, preorder, telemetry, user, vehicle
├── src/main/resources/
│   ├── application.properties    # PostgreSQL, Flyway, JWT, SMTP, Payment sandbox, Frontend URL
│   └── db/migration/             # Flyway V1..V11 (không sửa V1–V10 đã chạy)
├── src/test/java/                # Unit & Integration tests (JUnit 5 + @MockitoBean)
├── docs/                         # SRS, ARCHITECTURE, API_REFERENCE, CONVENTIONS, TROUBLESHOOTING
├── .github/workflows/            # ci.yml + issue-bot.yml + pr-bot.yml + stale-bot.yml
├── .agents/skills/               # AI Agent skills cho Spring Boot & Fullstack QA
├── docker-compose.yml            # PostgreSQL 16 + Mailpit + VinFast-BE (JDK 25)
└── README.md / AGENTS.md / GEMINI.md / MEMORY.md / CONTRIBUTING.md / CHANGELOG.md / ROADMAP.md
```

## Tài khoản Seed Mặc định (Local Demo)
| Username | Email | Password | Role | Trung tâm |
| :--- | :--- | :--- | :--- | :--- |
| `admin` | `admin@vinfast.vn` | `password123` | `ADMIN` | Toàn hệ thống |
| `evmstaff` | `sarah.lee@vinfast.vn` | `password123` | `EVM_STAFF` | HQ |
| `scstaff` | `staff.hanoi@servicecenter.com` | `password123` | `SC_STAFF` | `SC-HANOI-01` |
| `sctech` | `tech.hanoi@servicecenter.com` | `password123` | `SC_TECHNICIAN` | `SC-HANOI-01` |
| `scstaff2` | *(theo seed V1)* | `password123` | `SC_STAFF` | `SC-HCMC-01` |
| `sctech2` | *(theo seed V1)* | `password123` | `SC_TECHNICIAN` | `SC-HCMC-01` |

## Cài đặt & Chạy Local
Yêu cầu: **Docker Desktop** (khuyến nghị) hoặc **Java 25 LTS + Maven 3.9+ + PostgreSQL 16**.

```powershell
# Khởi động fullstack BE (PostgreSQL 16 + Mailpit + Spring Boot JDK 25)
docker compose up -d --build

# Chạy toàn bộ test suite trong Docker / local Maven
mvn -B test
```

- **API Base URL:** `http://localhost:8080/api/v1`
- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **Actuator Health:** `http://localhost:8080/actuator/health`
- **Mailpit Web UI:** `http://localhost:8025` (SMTP `:1025`)

## Tài liệu Tham khảo
- [Đặc tả Yêu cầu & Diagrams (`docs/SRS.md`)](docs/SRS.md)
- [Tham chiếu REST API (`docs/API_REFERENCE.md`)](docs/API_REFERENCE.md)
- [Kiến trúc Hệ thống (`docs/ARCHITECTURE.md`)](docs/ARCHITECTURE.md)
- [Hướng dẫn Triển khai Production (`docs/PRODUCTION_RUNBOOK.md`)](docs/PRODUCTION_RUNBOOK.md) (`docker-compose.prod.yml`, `.env.prod.example`, `scripts/backup-postgres.sh`, `.github/workflows/cd.yml`)
- [Lộ trình & Tiến độ (`ROADMAP.md`)](ROADMAP.md) · [Changelog (`CHANGELOG.md`)](CHANGELOG.md)
- [Hướng dẫn Đóng góp (`CONTRIBUTING.md`)](CONTRIBUTING.md) · [Quy chuẩn AI Agent (`AGENTS.md`)](AGENTS.md)
