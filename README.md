# VinFast-BE (`ev-warranty-system`)

Backend REST & STOMP WebSocket cho hệ thống **Quản lý Bảo hành Xe điện (EV Warranty & Service Center)** và **Nền tảng Vận hành Đội xe / Đặt cọc B2C (VinFast EV Platform)**.

## Công nghệ chính
- **Runtime & Framework:** Java 21, Spring Boot 3.2.0
- **Database & Migration:** PostgreSQL, Flyway (`src/main/resources/db/migration/V1`–`V5`)
- **Security:** Spring Security, Stateless JWT (`jjwt` 0.12.3), RBAC (`UserRole`)
- **Realtime & Docs:** STOMP WebSocket (`/ws`, `/ws/raw`), Springdoc OpenAPI 2.3.0, AOP Audit (`@Auditable`), Caffeine/Simple Cache

## Cấu trúc Thư mục
```text
VinFast-BE/
├── src/main/java/com/oem/evwarranty/
│   ├── common/          # Config (Security, JWT, WebSocket, Cache, OpenAPI), DTO, Enums, AOP Audit, Exceptions
│   └── domain/          # 16 domain modules (analytics, audit, booking, calendar, campaign, chat, claim, client, customer, driver, financial, inventory, preorder, telemetry, user, vehicle)
├── src/main/resources/  # application.properties, db/migration/V1..V5
├── src/test/java/       # 26 file unit & integration tests
├── docs/SRS.md          # Đặc tả yêu cầu phần mềm & Mermaid diagrams
├── .agents/skills/      # AI Agent skills cho Spring Boot & Fullstack QA
├── AGENTS.md / GEMINI.md / MEMORY.md / CONTRIBUTING.md / LICENSE
```

## Cài đặt & Chạy Local
Yêu cầu: Java 21, Maven 3.9+, PostgreSQL.

```powershell
# 1. Tạo cấu hình môi trường từ .env.example (nếu cần)
# 2. Chạy ứng dụng
mvn spring-boot:run

# 3. Chạy toàn bộ test
mvn test
```

- **Swagger UI:** `http://localhost:8080/swagger-ui/index.html`
- **Actuator Health:** `http://localhost:8080/actuator/health`

## Tài liệu Tham khảo
- [Đặc tả Yêu cầu Phần mềm & Diagrams (docs/SRS.md)](docs/SRS.md)
- [Hướng dẫn Đóng góp (CONTRIBUTING.md)](CONTRIBUTING.md)
- [Quy chuẩn AI Agent (AGENTS.md)](AGENTS.md)
