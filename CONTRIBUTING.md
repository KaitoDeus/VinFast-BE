# Hướng dẫn Đóng góp - VinFast-BE

Cảm ơn bạn đã đóng góp cho `VinFast-BE` (`vinfast-ev-platform`).

## 1. Quy trình Git
- Branch chính: `main` (`https://github.com/KaitoDeus/VinFast-BE.git`).
- Sử dụng Conventional Commits:
  - `feat(scope): ...`
  - `fix(scope): ...`
  - `refactor(scope): ...`
  - `docs(scope): ...`
  - `test(scope): ...`

## 2. Quy chuẩn Code Backend
- **API Response:** Mọi endpoint mới hoặc refactor phải trả `ResponseEntity<ApiResponse<T>>` và dùng `ApiPagination.fromPage(Page<?>)` (1-based). Không trả trực tiếp JPA entity.
- **Database Migration:** Mọi thay đổi bảng/cột phải đi qua Flyway (`src/main/resources/db/migration/V<next>__<name>.sql`).
- **Bảo mật:** Gắn `@PreAuthorize` cho endpoint không công khai; không trả `temporaryPassword` hay thông tin nhạy cảm trong response.
- **Encoding:** Lưu toàn bộ file với UTF-8, tránh lỗi mojibake tiếng Việt.

## 3. Kiểm thử trước khi Push
Bắt buộc chạy và pass toàn bộ test trước khi commit/push:
```powershell
mvn test
```

Khi thay đổi API contract hoặc schema database, vui lòng cập nhật tương ứng [docs/SRS.md](docs/SRS.md) và [MEMORY.md](MEMORY.md).
