# Review 1 feedback and how it was addressed

Review comment: *Strengthen direct JDBC implementation, replace custom authentication with Spring Security, remove default credentials, implement database migrations, add automated tests, and exclude generated cache and log files from GitHub.*

| Feedback | What changed | Where |
| --- | --- | --- |
| Strengthen direct JDBC implementation | Added `ReportingJdbcRepository` (`NamedParameterJdbcTemplate`, bound parameters, `JOIN`/`GROUP BY`/aggregates). Analytics now run in SQL instead of loading all enrollments into memory and looping; added course, assignment and student-progress reports with new `/api/reports/**` endpoints. `JdbcHealthService` now reports the Flyway schema version and returns 503 if the database is down. | `ReportingJdbcRepository.java`, `JdbcHealthService.java`, `LmsService.java`, `ApiController.java` |
| Replace custom authentication with Spring Security | Removed the hand-written `HandlerInterceptor`, `@RequireRole`, `@PublicEndpoint`, `HttpSession` handling and the home-made HMAC token. Added a `SecurityFilterChain` with the OAuth2 resource-server JWT support (HS256), stateless sessions, CORS configuration, and `@PreAuthorize` rules per endpoint. Inactive users are rejected on every request. Removed the plain-text password fallback and the legacy e-mail alias mapping. | `SecurityConfig.java`, `TokenService.java`, `ApiController.java` |
| Remove default credentials | No hard-coded users, passwords, database credentials or signing secret remain. DB settings and `LMS_AUTH_SECRET` have no defaults (startup fails without them). The first admin comes from `LMS_BOOTSTRAP_ADMIN_*` env vars. Sample accounts are only created under the opt-in `demo` profile with `LMS_DEMO_PASSWORD`. `docker-compose.yml` and `run-local.ps1` read secrets from the environment; `.env.example` documents them. | `application.properties`, `AccountBootstrap.java`, `DemoData.java`, `docker-compose.yml`, `run-local.ps1`, `.env.example` |
| Implement database migrations | Added Flyway with `V1` (baseline schema) and `V2` (column widths + indexes). Hibernate is now `ddl-auto=validate`. Existing databases are baselined at V1. | `db/migration/*.sql`, `pom.xml`, `application.properties` |
| Add automated tests | MockMvc integration tests (authentication, authorization, ownership), JDBC repository tests and migration/health tests, running on H2 with the real migrations and random per-run secrets. GitHub Actions runs `mvn verify` and the Angular build. | `backend/src/test/**`, `.github/workflows/ci.yml` |
| Exclude generated cache and log files | Deleted `*.log`, `*.err` and `frontend/.angular/` from the project and extended `.gitignore` (logs, `.angular/`, `*.tsbuildinfo`, `.env`, build output). | `.gitignore` |

## Also fixed while in there

- `Course.syllabus`, `Assignment.description`, `Submission.content` and `Submission.feedback` were mapped as `VARCHAR(255)` while the API accepts up to 4000-10000 characters, so long values failed at the database. Entities and migrations now match the validation limits.
- Enrollment, submission and per-student read endpoints trusted a `studentId` / `studentName` from the request body; they now use the authenticated user. Instructor analytics ignore a caller-supplied `instructorId`.

## Remove already-committed generated files from Git

If the log and cache files were committed earlier, `.gitignore` alone does not untrack them:

```bash
git rm -r --cached frontend/.angular
git rm --cached backend/*.log backend/*.err frontend/*.log frontend/*.err
git commit -m "Stop tracking generated cache and log files"
```

Anything that was ever committed with a password in it (e.g. earlier README or seed data) remains in Git history; rotate those credentials if they were ever used outside local development.
