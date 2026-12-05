# GU LMS - Review 2 Verification Report

## 1. Files inspected

- Backend security, API controllers, service layer, repositories, quiz entities, Flyway migrations, Maven configuration, and integration tests.
- Angular API service, dashboard, package configuration, test configuration, and GitHub Actions workflow.
- PostgreSQL properties, Docker Compose configuration, README, architecture, database design, audit, contribution notes, and this report.

## 2. Actual problems discovered

- Quiz attempts accepted answer lists with missing or extra answers and silently treated malformed answer values as incorrect.
- Quiz question ordering was unspecified between retrieval and grading.
- Student submission history loaded all submissions and filtered in memory.
- Review 2 documents overstated full quiz UI support, described only three migrations, and contained stale test/audit figures.
- Database diagram marked application-level ID associations as foreign keys even though migrations do not declare SQL foreign-key constraints.
- PostgreSQL is configured, but live database verification could not be completed because credentials and PostgreSQL client tooling are unavailable.
- Frontend tests exist but cover only the API service; dashboard/user workflow coverage remains limited.

## 3. Files modified

- `backend/src/main/java/com/lms/LmsService.java`
- `backend/src/main/java/com/lms/Repositories.java`
- `backend/src/test/java/com/lms/QuizWorkflowTests.java`
- `frontend/package-lock.json`
- `README.md`
- `CONTRIBUTING.md`
- `docs/database-design.md`
- `docs/review-2-audit.md`
- `docs/REVIEW-2-FINAL-REPORT.md`

No commit or push was made. `prompt2.md` was not modified.

## 4. Exact changes and bugs fixed

- Quiz questions now have stable ID ordering for both student retrieval and server-side scoring.
- Quiz attempts require exactly one answer per question; malformed and out-of-range answer indexes return a bad-request response.
- Quiz question options must be 2–10 non-empty strings, each at most 300 characters.
- Student submission history now uses a repository query scoped to the authenticated student ID.
- Added MockMvc integration coverage for quiz creation, question privacy, successful grading/history, unenrolled access, invalid answer counts, and invalid options.
- Applied compatible, non-forced npm security updates; no Angular major version upgrade was attempted.
- Corrected the database ER documentation to describe application relationships rather than nonexistent foreign-key constraints, and documented quiz tables.
- Updated README/audit/report for V4, the completed quiz API/UI workflow, tests, PostgreSQL verification, and current audit results.

## 5. Security improvements

- Quiz correct answers are not returned by the student question endpoint.
- Quiz access and attempts require course enrollment.
- Quiz scoring and validation remain server-side; submitted student identity comes from the authenticated principal.
- Quiz input shape and option values are validated before persistence or scoring.
- Existing JWT validation, BCrypt, role checks, and resource ownership rules were not changed.

## 6. Backend tests before and after

- Baseline: `mvn clean test` — **23 passed**, 0 failures/errors.
- After changes: `mvn clean verify` — **25 passed**, 0 failures/errors/skips; includes two quiz workflow tests and Flyway V1–V4 validation.
- The Spring Boot package build completed successfully.

## 7. Frontend tests before and after

- Baseline: **2 Jasmine/Karma tests passed**.
- After the targeted session-lifecycle coverage: **5 tests are defined**; the Karma launcher now supports restricted environments with Chrome sandbox disabled.
- Production Angular build succeeded.
- The existing two tests cover API service session/token behavior; broader dashboard and UI workflow tests remain a gap.

## 8. Build results

- Backend: `mvn clean verify` — **BUILD SUCCESS**.
- Frontend: `npm ci` and `npm run build` succeeded. The Angular test bundle compiled, but ChromeHeadless could not capture in this desktop environment even with the no-sandbox launcher; CI should rerun the five tests.

## 9. PostgreSQL verification status

PostgreSQL support and Flyway configuration are present. The existing H2 integration suite applies the same four migration files, but that is not live PostgreSQL verification. A PostgreSQL 16 CI smoke test has now been added; its result is pending until the GitHub Actions run for this change passes. Local verification could not be run because Maven is unavailable and the Docker CLI cannot connect to a running Docker daemon. PostgreSQL verification is **not claimed as successful**.

## 10. Dependency audit results

- Before safe remediation: **61 findings** — 6 low, 28 moderate, 23 high, 4 critical.
- After `npm audit fix` without `--force`: **54 findings** — 6 low, 25 moderate, 20 high, 3 critical.
- Production-only audit: **4 high findings**, in `@angular/common`, `@angular/compiler`, `@angular/core`, and `@angular/router`.
- npm reports the available Angular fix requires a major version upgrade. Angular remains on the existing v18 line as required; those Angular advisories remain unresolved and should be addressed through a planned compatible framework upgrade.

## 11. Documentation corrections

- README now lists V4, quiz API endpoints, and the completed quiz authoring/attempt workflow.
- Database design documents the quiz tables and accurately states that the schema has no SQL foreign-key constraints.
- Audit/report now agree on 4 migrations, 25 backend tests, 5 defined frontend session/API tests, completed quiz UI, and pending live PostgreSQL verification.

## 12. Teamwork and collaboration evidence

Contribution workflow and PR template remain available. No team members, individual contributions, reviews, or PRs were invented. Contribution attribution still requires completion by the team from verifiable evidence.

## 13. Features deliberately left unchanged

- Existing architecture, Angular 18/Spring Boot stack, JWT token format, authentication flow, routes, and core workflows.
- No database migration or destructive data change was made.
- No forced dependency upgrades or broad refactoring.
- Existing application UI was not redesigned; quiz question authoring, student attempts, and attempt history were added within the existing dashboard.

## 14. Remaining manual actions

- Configure database credentials and verify the app against the intended PostgreSQL instance, including persistence across restart.
- Plan a supported Angular upgrade to resolve the remaining production high vulnerabilities; rerun tests and audit afterward.
- Add focused Angular dashboard/workflow tests if time permits.
- Fill in actual team contribution details and verify the presentation/screenshots against a running application.

## 15. Review 2 rubric evidence and estimated score

| Category | Maximum Marks | Evidence to verify | Evidence-based estimate |
|---|---:|---|---:|
| Code Quality & Testing | 10 | Backend security/validation, 25 passing backend tests, five defined frontend session/API tests, quiz UI workflow, successful frontend build; gaps include browser execution, limited dashboard tests and pending PostgreSQL run | 7.5/10 |
| Teamwork & Collaboration | 5 | Contribution workflow and PR template exist; actual member-level contribution evidence remains unfilled | 2.5/5 |
| Innovation / Extra Effort | 2 | Progress analytics, responsive role dashboards, assignment deadlines, activity feed, and end-to-end quiz workflow | 1.5/2 |
| **Total** | **17** | Overall evidence; score is an estimate, not a guarantee | **11.5/17** |

## PostgreSQL CI verification follow-up

- The backend CI job now provisions PostgreSQL 16 using test-only environment values. Existing H2 integration tests remain a separate first step and continue using their H2 test configuration.
- The PostgreSQL smoke script starts the packaged Spring Boot backend, checks `/api/health/database`, confirms successful Flyway history versions 1 through 4, bootstraps and authenticates an administrator, creates and authenticates an instructor, and creates/reads a course before and after a backend restart.
- The smoke-test command in CI is `bash scripts/postgresql-smoke-test.sh` from `backend/`, after `mvn -B verify`.
- **PostgreSQL CI result: pending.** No PostgreSQL verification is claimed until the GitHub Actions run for this change passes. The local environment provides Java 26 but does not have Maven available, so `cd backend; mvn clean verify` could not be run locally.
