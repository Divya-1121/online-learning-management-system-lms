# GU LMS

GU LMS is a full-stack online learning management system for managing courses, users, enrollments, learning materials, assignments, grades, and progress. It includes a responsive Angular frontend, a Spring Boot REST API, and PostgreSQL persistence.

## Features

- Role-based dashboards for administrators, instructors, and students
- User and course management
- Course catalog, enrollment, and learning-material access
- Assignment creation, submission, grading, and feedback
- Multiple-choice quiz creation, question management, attempts, scoring, and attempt history for instructors and enrolled students
- Student progress and enrollment metrics
- Analytics overview and recent activity feed
- PostgreSQL persistence with Flyway-versioned schema migrations
- Spring Security with stateless JWT authentication, BCrypt password hashing and per-endpoint role rules
- SQL reporting through `NamedParameterJdbcTemplate` (analytics, course, assignment and student-progress reports)
- Automated backend test suite (MockMvc integration tests on H2 + the real migrations)
- Responsive interface with search, charts, course cards, and data tables

## Screenshots

Captured at 1440 px (desktop) and 390 px (phone) with sample data.

| Sign in | Administrator |
| --- | --- |
| ![Sign in](docs/screenshots/login-desktop.png) | ![Admin dashboard](docs/screenshots/admin-overview-desktop.png) |

| Instructor | Student |
| --- | --- |
| ![Instructor assignments](docs/screenshots/instructor-assignments-desktop.png) | ![Student learning](docs/screenshots/student-learning-desktop.png) |

| Phone | Phone, menu open |
| --- | --- |
| <img src="docs/screenshots/student-overview-mobile.png" width="260" alt="Student dashboard on a phone"> | <img src="docs/screenshots/student-drawer-mobile.png" width="260" alt="Navigation drawer on a phone"> |

### Responsive behavior

| Width | Layout |
| --- | --- |
| above 1050 px | Full sidebar, four-column statistics |
| 700 - 1050 px | Compact sidebar, two columns |
| below 700 px | Navigation moves into a menu drawer (button in the header, closes with Esc or a tap outside), single-column cards, tables scroll inside their panel |

## Technology stack

- **Frontend:** Angular 18, TypeScript, RxJS
- **Backend:** Java 25, Spring Boot 3.5, Spring Web, Spring Security (OAuth2 resource server / JWT), Spring Data JPA, Spring JDBC, Flyway, Bean Validation
- **Database:** PostgreSQL 16
- **Build tools:** npm and Maven
- **Testing / CI:** JUnit 5, MockMvc, H2, GitHub Actions
- **Optional tooling:** Docker Compose

## Project structure

```text
backend/       Spring Boot API and domain logic
frontend/      Angular application
docs/          Architecture and project documentation
docs/           Architecture, database design (ER diagram), review notes
.github/       CI workflow
run-local.ps1  Windows helper script for starting the application
```

## Getting started

### Prerequisites

- JDK 25
- Maven
- Node.js and npm
- PostgreSQL 16, or Docker Desktop with Docker Compose

### 1. Configure secrets

The application ships **without any built-in credentials** and refuses to start if they are missing.
Copy `.env.example`, fill in every value and export them in your shell (or load them with your IDE / `docker compose --env-file`).

```bash
cp .env.example .env
openssl rand -base64 48        # use for LMS_AUTH_SECRET and strong passwords
```

| Variable | Required | Purpose |
| --- | --- | --- |
| `DATABASE_URL` | yes | JDBC URL, e.g. `jdbc:postgresql://localhost:5432/gu_lms` |
| `DATABASE_USERNAME` | yes | Database user |
| `DATABASE_PASSWORD` | yes | Database password |
| `LMS_AUTH_SECRET` | yes | HMAC key used to sign JWTs (at least 32 characters) |
| `LMS_BOOTSTRAP_ADMIN_EMAIL` | first run | Email of the first administrator |
| `LMS_BOOTSTRAP_ADMIN_PASSWORD` | first run | Password of the first administrator (at least 12 characters) |
| `LMS_TOKEN_TTL_MINUTES` | no | Token lifetime, default 480 |
| `LMS_ALLOWED_ORIGINS` | no | Comma-separated CORS origins, default `http://localhost:4200` |

The bootstrap administrator is created only when the database contains no admin. Additional users are created by that admin from the dashboard (or via `POST /api/users`), and students can self-register.

### 2. Start PostgreSQL

```bash
docker compose up -d postgres      # reads DATABASE_USERNAME / DATABASE_PASSWORD from .env
```

To use an existing PostgreSQL installation instead, create an empty database named `gu_lms` and point `DATABASE_URL` at it.
Flyway creates and upgrades all tables on startup; Hibernate only validates the result (`ddl-auto=validate`).

### 3. Start the backend

```bash
cd backend
mvn spring-boot:run
```

The API is available at `http://localhost:8080/api`.

### 4. Start the frontend

In a second terminal:

```bash
cd frontend
npm install
npm start
```

Open `http://localhost:4200` in a browser and sign in with the bootstrap administrator.

On Windows, `run-local.ps1` can start the database checks, backend, and frontend together once the environment variables above are set.

## Optional demo data

For demonstrations you can load sample courses, lessons and three sample accounts (`admin@gu-lms.com`, `instructor@gu-lms.com`, `student@gu-lms.com`).
The shared password is **not stored in the repository**; you choose it at start-up:

```bash
export LMS_DEMO_PASSWORD='choose-a-password-of-12+-chars'
SPRING_PROFILES_ACTIVE=demo mvn spring-boot:run
```

Never enable the `demo` profile in a deployed environment.

## Database migrations

Schema changes live in `backend/src/main/resources/db/migration` as `V<n>__description.sql` files and are applied by Flyway at start-up.

- `V1__initial_schema.sql` - baseline tables and constraints
- `V2__widen_text_columns_and_add_indexes.sql` - text column sizes aligned with API validation, plus lookup indexes
- `V3__submission_constraints_and_lookup_indexes.sql` - submission uniqueness and reporting/lookup indexes
- `V4__quiz_support.sql` - quiz, quiz questions and quiz attempt tables

Never edit an applied migration; add a new `V<n+1>` file instead. Databases that were created by the earlier `ddl-auto=update` setup are baselined at version 1 automatically and then receive V2.

## Security model

- `POST /api/auth/login` and `/api/auth/register` return a signed JWT (HS256). Clients send it as `Authorization: Bearer <token>`; there are no server sessions or cookies.
- Passwords are hashed with BCrypt. Plain-text passwords are never accepted or stored.
- Spring Security validates every request. Roles are declared with `@PreAuthorize` on each endpoint.
- The user and role are re-read from the database on every request, so deactivating an account or changing a role takes effect immediately.
- Enrollment, submissions and lesson completion use the authenticated user's identity, never ids from the request body; students can only read their own learning data; instructors' analytics and reports are always scoped to their own courses.

## Testing

```bash
cd backend
mvn verify
```

The tests boot the full application on in-memory H2 using the same Flyway migrations, generate their own random secrets, and cover authentication, authorization, quiz workflows, the JDBC reports and the migrations. GitHub Actions (`.github/workflows/ci.yml`) runs backend tests, frontend tests, and the frontend build on every push and pull request.

The backend H2 integration tests and live PostgreSQL verification are separate checks. CI also starts PostgreSQL 16 with test-only environment credentials, starts the packaged backend against it, checks `/api/health/database` and successful Flyway versions V1-V4, then authenticates an instructor to create and read a course. It stops and restarts the backend and verifies the instructor can log in and read the same course again. The smoke-test script is `backend/scripts/postgresql-smoke-test.sh`; a passing H2 test suite alone does not establish PostgreSQL connectivity or persistence. Report PostgreSQL verification as passed only after the corresponding GitHub Actions job succeeds.

Frontend tests and production build:

```bash
cd frontend
npm ci
npm test -- --watch=false --browsers=ChromeHeadlessNoSandbox
npm run build
```

## API areas

The backend exposes endpoints for authentication, users, courses, lessons, enrollments, progress, assignments, submissions, quizzes, analytics, activity, settings, and database health checks.

Key resources include `/api/auth/login`, `/api/users`, `/api/courses`, `/api/enrollments`, `/api/assignments`, `/api/submissions`, `/api/courses/{courseId}/quizzes`, `/api/quizzes/{quizId}/questions`, `/api/quizzes/{quizId}/attempt`, `/api/analytics/overview`, `/api/activity`, and `/api/health/database`.

JDBC-backed report endpoints:

| Endpoint | Roles | Description |
| --- | --- | --- |
| `GET /api/analytics/overview` | admin, instructor | Totals, completion rate and six-month enrollment trend |
| `GET /api/reports/courses` | admin, instructor | Enrolled / completed / average progress / assignments per course |
| `GET /api/reports/courses/{id}/assignments` | admin, instructor | Submissions, graded count and average grade per assignment |
| `GET /api/reports/students/{id}/progress` | all (students: self only) | Course progress with lesson counts |

## Production considerations

- Serve everything over HTTPS and keep secrets in your platform's secret manager, not in files.
- Use a dedicated, least-privilege database user and rotate `LMS_AUTH_SECRET` periodically (this invalidates existing tokens).
- The frontend API URL is set in `frontend/src/environments` (`apiUrl`); the production build uses `/api` behind a reverse proxy.
- Store uploaded course materials in durable object storage.
- Consider refresh tokens / token revocation and login rate limiting if the deployment is internet-facing.

## Documentation

- [`docs/architecture.md`](docs/architecture.md) - layers, security flow and design decisions
- [`docs/database-design.md`](docs/database-design.md) - ER diagram, tables, connectivity
- [`CONTRIBUTING.md`](CONTRIBUTING.md) - branching, formatting and pull-request workflow
- [`docs/review-2-audit.md`](docs/review-2-audit.md) - Review 2 feature and quality audit
- [`docs/REVIEW-2-FINAL-REPORT.md`](docs/REVIEW-2-FINAL-REPORT.md) - final build, test, and submission report
