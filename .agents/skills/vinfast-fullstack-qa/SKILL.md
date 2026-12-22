---
name: vinfast-fullstack-qa
description: Verification and API contract checklist for VinFast-BE before committing and pushing.
---

# VinFast-BE QA & Verification Skill

## Verification Command
```powershell
mvn test
```

## Checklist
1. Confirm `ApiResponse<T>` / `ApiPagination` contract on new/updated endpoints.
2. Confirm `@PreAuthorize` and CORS rules in `SecurityConfig`.
3. Confirm UTF-8 encoding for Vietnamese strings.
4. Commit and push `VinFast-BE` to `origin main`.
