## Mô tả thay đổi
<!-- Mô tả ngắn gọn vấn đề hoặc tính năng bạn đã thực hiện -->

## Loại thay đổi
- [ ] `feat`: Tính năng mới
- [ ] `fix`: Sửa lỗi
- [ ] `refactor`: Tái cấu trúc mã nguồn
- [ ] `docs`: Cập nhật tài liệu / SRS
- [ ] `test`: Bổ sung / cập nhật test

## Checklist VinFast-BE
- [ ] Đã chạy `mvn test` và pass toàn bộ
- [ ] Endpoint mới/sửa trả về `ApiResponse<T>` & `ApiPagination` (không trả raw JPA entity)
- [ ] Thay đổi DB schema đã có Flyway migration (`V*__*.sql`)
- [ ] Đã kiểm tra `@PreAuthorize` và không lộ dữ liệu nhạy cảm
