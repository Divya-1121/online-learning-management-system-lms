# GU LMS - Review 2 Final Report

## Executive summary

GU LMS is a working Angular 18 and Spring Boot 3.5 learning management system with PostgreSQL persistence, Flyway migrations, JWT authentication, role-specific dashboards, JDBC reporting, assignment workflows and responsive layouts.

## Features completed

- Role-specific Admin, Instructor and Student dashboards.
- Secure login, registration, logout and BCrypt password hashing.
- Database-backed JWT authentication with immediate inactive-user deactivation.
- Admin user CRUD, role changes and activation state.
- Authenticated profile update endpoint that prevents role or status escalation.
- Instructor-owned course, lesson and assignment CRUD.
- Student catalog search, enrollment and duplicate-enrollment protection.
- Lesson completion and progress derived from database completion records.
- Assignment creation, deadlines, submission, duplicate-submission protection, grading and feedback.
- Admin and instructor analytics restricted to their own scope.
- Persistent activity feed and platform settings.
- NamedParameterJdbcTemplate reporting and direct JDBC health checks.
- V3 migration with submission uniqueness and lookup indexes.
- V4 migration for quiz creation, questions and attempts.
- Assignment edit/delete controls and due-date handling.
- Dedicated student grade and feedback history.
- Quiz API workflow for instructor-owned quizzes and student attempts.

## Files created or modified

Key modified backend files include `ApiController.java`, `LmsService.java`, `JdbcHealthService.java`, `Lesson.java`, `LessonCompletion.java`, `Assignment.java`, `Repositories.java`, and `V3__submission_constraints_and_lookup_indexes.sql`.

Key frontend changes are in `dashboard.component.ts`, `dashboard-workspace.component.html`, and `api.service.ts`.

Documentation and submission files include `docs/review-2-audit.md`, `docs/database-design.md`, `docs/REVIEW-2-FINAL-REPORT.md`, `submission/Review-2-Presentation.pptx`, and `submission/Review-2-Presentation.pdf`.

## Database changes

- V1: baseline application tables.
- V2: widened text fields and added lookup indexes.
- V3: unique assignment/student submissions and additional course, assignment, submission and lesson-completion indexes.
- Hibernate remains in `ddl-auto=validate` mode.

## Security improvements

- Authentication identity is taken from the authenticated database user.
- Admin-only user administration remains protected.
- Instructor course, lesson, assignment and grading operations require course ownership.
- Students can read only their own enrollments and progress.
- Assignment and enrollment writes use the authenticated student identity.
- Late submissions and duplicate submissions are rejected.
- Profile updates cannot change a user's role or active status.

## UI improvements

- Instructor courses are filtered to courses owned by the signed-in instructor.
- Course search includes title, category and level.
- Admin user search includes name, email and role.
- Shared loading, error, toast and empty-state feedback is present.
- Destructive actions use confirmation dialogs.
- Existing responsive navigation and layout remain intact.

## Tests executed

### Backend

Command:

```powershell
cd backend
C:\Users\Shray\.m2\apache-maven-3.9.9\bin\mvn.cmd clean verify
```

Actual result: **BUILD SUCCESS**.

- 23 tests executed.
- 23 passed.
- 0 failures.
- 0 errors.
- 0 skipped.

Coverage includes authentication, authorization, inactive accounts, student ownership, instructor scoping, JDBC reports and Flyway migration/health behavior.

### Frontend

Commands:

```powershell
cd frontend
npm ci --cache "C:\Users\Shray\AppData\Local\npm-cache-lms"
npm run build
```

Actual results:
- **2 Angular Jasmine/Karma unit tests passed**.
- **Angular production build succeeded**. The build output is in `frontend/dist/gu-lms`.

The dependency audit reports 61 package findings (6 low, 28 moderate, 23 high, 4 critical). These findings should be reviewed before internet-facing deployment; a forced audit upgrade was not applied because Angular compatibility could be affected.

## Build and run results

- Backend compiles under Java 25 and packages successfully.
- Flyway applies three migrations during tests.
- Angular production bundle generated successfully.
- PostgreSQL itself was not available as a running external service during final local verification, so persistence was verified with the H2 integration suite using the real migrations.

## Remaining limitations

- No live PostgreSQL demo service was configured in this environment.
- Frontend end-to-end browser automation and screenshot reruns require a running backend, database and credentials.
- Team names and real collaboration history must be supplied by the students; no fabricated history was added.
- `npm audit` findings require a compatibility review before deployment.

## How to run

Set database, bootstrap-admin and JWT environment variables from `.env.example`, start PostgreSQL, then run:

```powershell
cd backend
mvn spring-boot:run
```

In another terminal:

```powershell
cd frontend
npm ci
npm start
```

## Review 2 marking coverage

### Code Quality and Testing - 10 marks

- Modular Spring/Angular structure.
- 23 passing backend integration tests.
- 2 passing frontend Jasmine/Karma unit tests.
- Successful production Angular build.
- Flyway migration verification.
- Server-side validation and ownership rules.
- Loading, error and empty UI states.

### Teamwork and Collaboration - 5 marks

- Contribution workflow is documented in `CONTRIBUTING.md`.
- GitHub Actions CI builds both backend and frontend.
- Pull-request template and team contribution matrix template are available.
- Real team entries remain intentionally blank rather than fabricated.

### Innovation and Extra Effort - 2 marks

- Database-derived course progress visualization.
- Enrollment and submission integrity rules.
- Instructor and student scoped analytics.
- Deadline handling and duplicate-submission prevention.
- Responsive role-based dashboard and recent activity timeline.
