# Hướng dẫn Đóng góp - VinFast-BE

Cảm ơn bạn đã đóng góp cho `VinFast-BE` (`vinfast-be`).

## 1. Quy trình Git
- Branch chính: `main` (`https://github.com/KaitoDeus/VinFast-BE.git`).
- Commit độc lập với `VinFast-FE` theo Conventional Commits (`feat`, `fix`, `refactor`, `test`, `docs`, `chore`).

## 2. Quy chuẩn Code Backend
- **Stack:** Java `25` LTS, Spring Boot `3.5.5`, Lombok `1.18.40`, PostgreSQL `16`.
- **API Response:** Trả `ResponseEntity<ApiResponse<T>>`, dùng `ApiPagination.fromPage(Page<?>)` (1-based) hoặc `VIA_DTO`. Không trả trực tiếp JPA entity.
- **Database Migration:** Mọi thay đổi schema phải tạo file Flyway mới (`src/main/resources/db/migration/V<next>__<name>.sql`). Tuyệt đối **không sửa** migration `V1`–`V11` đã áp dụng. Giữ `ddl-auto=validate` và `open-in-view=false`.
- **Bảo mật & RBAC:** Gắn `@PreAuthorize` hoặc rule trong `SecurityConfig`; không trả `temporaryPassword` hay admin PII cho role thấp.
- **Testing:** Dùng `@MockitoBean` (thay `@MockBean`), thêm `@Transactional` cho integration test ghi DB.
- **Encoding & Config:** Lưu UTF-8; dùng env var `${FRONTEND_URL}` thay vì hardcode `localhost:3000`.

## 3. Kiểm thử trước khi Push
CI (`.github/workflows/ci.yml`) tự động chạy `mvn -B test`. Chạy local trước khi push:
```powershell
mvn -B test
```

Khi thay đổi API contract hoặc schema database, vui lòng cập nhật tương ứng [docs/SRS.md](docs/SRS.md), [docs/API_REFERENCE.md](docs/API_REFERENCE.md), và [MEMORY.md](MEMORY.md).
