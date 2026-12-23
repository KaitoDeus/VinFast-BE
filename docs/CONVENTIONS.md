# Engineering Conventions & Coding Guidelines — VinFast-BE

## 1. Java 25 & Spring Boot 3.5 Best Practices
- **Constructor Injection:** Use `private final` fields with constructor injection (or `@RequiredArgsConstructor`). Avoid field `@Autowired`.
- **DTO & Response Contract:** Never expose `@Entity` instances from controllers; return `ResponseEntity<ApiResponse<T>>` using explicit `*Mapper.java` components and `ApiPagination` (1-based) or `VIA_DTO`.
- **Validation:** Annotate request DTOs with `jakarta.validation.constraints` (`@NotNull`, `@NotBlank`, `@Size`, `@Min`) and throw descriptive exceptions mapped by `GlobalExceptionHandler`.
- **Transactions (`open-in-view=false`):** Ensure services/controllers mapping lazy associations run inside `@Transactional` or `@Transactional(readOnly = true)`.
- **Security Config:** Use `new DaoAuthenticationProvider(userDetailsService)` (avoid deprecated no-arg constructor) and keep strict cross-role RBAC rules aligned with `VinFast-FE`.
- **UTF-8 & Env Config:** Keep Vietnamese strings UTF-8 encoded and read frontend origins via `${app.frontend.url:${FRONTEND_URL:http://localhost:3000}}`.

## 2. Testing Guidelines
- **Web Slice (`@WebMvcTest`):** Use `@MockitoBean` (`org.springframework.test.context.bean.override.mockito.MockitoBean`, never `@MockBean`), `@WithMockUser`, and `.with(csrf())` for mutating HTTP verbs.
- **Integration (`@SpringBootTest`):** Annotate mutating tests with `@Transactional` so runs stay isolated and never pollute PostgreSQL demo seed rows.

## 3. Git & PR Standards
Conventional Commits: `feat(scope): ...`, `fix(scope): ...`, `test(scope): ...`, `refactor(scope): ...`, `docs(scope): ...`, `chore(scope): ...`. Always pass `mvn -B test` (also enforced by `.github/workflows/ci.yml`).
