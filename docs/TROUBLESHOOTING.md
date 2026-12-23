# Troubleshooting Runbook — VinFast-BE

## 1. Security & Tests
- **HTTP 403 in `@WebMvcTest`:** Add `.with(csrf())` from `SecurityMockMvcRequestPostProcessors` on mutating requests (`POST`, `PUT`, `PATCH`, `DELETE`).
- **Deprecated `@MockBean`:** Spring Boot `3.5.5` uses `@MockitoBean` from `org.springframework.test.context.bean.override.mockito`.
- **Deprecated `DaoAuthenticationProvider()`:** Pass `userDetailsService` directly into `new DaoAuthenticationProvider(userDetailsService)`.
- **Cross-role passive `403`s:** Ensure `SC_STAFF` has read-only `GET` on `/evm/parts/**` & `/evm/allocations/**`, `EVM_STAFF` has read-only `GET` on `/sc/inventory/**`, and `SC_TECHNICIAN` uses `/sc/claims/**` (and `/sc/claims/technicians` instead of `/admin/users`).

## 2. Hibernate `open-in-view=false` & Serialization
- **`LazyInitializationException` during DTO mapping:** Annotate read controller/service boundaries with `@Transactional(readOnly = true)` (or fetch-join associations).
- **Infinite recursion (`StackOverflowError`):** Use explicit DTO mappers and keep `@JsonIgnore` on back-references and `User.password`.
- **`PageImpl` JSON serialization warning:** Handled globally via `@EnableSpringDataWebSupport(pageSerializationMode = VIA_DTO)` in `VinFastApplication`.

## 3. Flyway & PostgreSQL
- **`FlywayValidateException` (checksum mismatch):** Never edit applied migrations (`V1`–`V11`). Always add a forward migration (`V12__...sql`).
- **PowerShell `docker exec` quoting:** Pipe SQL via stdin (`"SELECT ...;" | docker exec -i vinfast-postgres psql -U postgres -d postgres`) to avoid PowerShell stripping quotes/backslashes.
- **Test DB pollution:** Always annotate DB-mutating integration tests with `@Transactional` so rows roll back cleanly.

## 4. Common Commands
```powershell
docker compose up -d --build
mvn -B test -Dtest=Vehicle*
mvn -B test
```
