# Contributing

## Workflow

1. Create a branch from `main`: `feature/<short-name>` or `fix/<short-name>`.
2. Keep commits small and use clear messages in the imperative mood (`Add course progress report`).
3. Open a pull request. At least one teammate reviews it before merging.
4. CI must pass (backend tests, frontend tests, and frontend production build) before merging.

## Code standards

| Area | Standard |
| --- | --- |
| Java | One class per file, Javadoc on classes and non-obvious methods, 4-space indent. Business rules go in `LmsService`; controllers stay thin. |
| SQL | Schema changes only through a new Flyway file `V<n>__description.sql`; never edit an applied migration. Bind parameters, never concatenate user input. |
| Angular | Typed models in `core/models.ts` (no `any`), server calls through `ApiService`, labelled form fields. |
| Formatting | Frontend: `npm run format` (Prettier). Backend: Google Java Format (AOSP style). |
| Secrets | Never commit passwords, tokens or `.env`; use environment variables (see `.env.example`). |

## Team contribution matrix template

| Team Member | Responsibility | Modules | Contribution |
|---|---|---|---|
| _Add name_ | Frontend | Angular dashboards and responsive UI | _Fill in verified contribution_ |
| _Add name_ | Backend | Spring Security and REST APIs | _Fill in verified contribution_ |
| _Add name_ | Database | PostgreSQL, JPA and Flyway | _Fill in verified contribution_ |
| _Add name_ | Testing / documentation | Test suite, CI and report | _Fill in verified contribution_ |

## Before opening a pull request

```bash
cd backend  && mvn verify          # tests
cd frontend && npm run format:check && npm run build
```
