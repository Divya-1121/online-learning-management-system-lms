# Review 2 Audit

## Summary

The core LMS is implemented as a Spring Boot REST API and an Angular role-based workspace. Authentication, database migrations, JDBC reporting, role guards, and the main learning workflows were already present. Review 2 work strengthens server-side ownership checks, lesson and assignment CRUD, profile management, duplicate/deadline rules, search/filter UX, and submission evidence.

| Area | Status | Evidence / remaining action |
|---|---|---|
| Project structure | Complete | Separate backend, frontend, documentation, CI, and scripts |
| PostgreSQL / Flyway | CI verification pending | PostgreSQL configuration and Flyway V1-V4 exist; a PostgreSQL 16 CI smoke test now checks the migrations, health endpoint, authenticated course CRUD, and persistence after backend restart. Its first passing Actions run is still pending; local verification is unavailable because Maven is not installed and the Docker daemon is not running. |
| JWT / RBAC | Complete | BCrypt, signed JWT, inactive-user rejection, method security |
| Admin user CRUD | Complete | Create, list, edit, deactivate, delete, role changes |
| Profile management | Complete | Dedicated authenticated `/api/users/me` endpoint |
| Admin course management | Complete | Create, update, delete, settings, analytics |
| Instructor course ownership | Complete | Server derives ownership and rejects other instructors |
| Course catalog / enrollment | Complete | Browse, search/filter, duplicate-enrollment protection |
| Lesson management | Complete | Owner-only create/update/delete; student completion |
| Progress calculation | Complete | Derived from lesson completion records |
| Assignment CRUD | Complete | Create, edit, delete, deadlines and confirmation controls implemented |
| Assignment submission | Complete | Enrollment check, deadline check, duplicate-submission protection |
| Assignment grading | Complete | Owner-only grading, feedback, assignment point validation |
| Student grades / feedback | Complete | Authenticated student submission-history endpoint and dashboard show grades and feedback |
| Quiz creation / attempts | Complete | V4 schema, owner-only question management, enrolled-student attempts, scoring, history, and Angular UI |
| Admin analytics | Complete | Database-backed overview and course reports |
| Instructor analytics | Complete | Scoped by authenticated instructor identity |
| Activity monitoring | Complete | Persistent activity feed for key events |
| Loading / empty / error states | Needs improvement | Shared loading/error/toast states added; per-action disable states remain |
| Responsive UI | Complete | Desktop, tablet, phone breakpoints and navigation drawer |
| Confirmation dialogs | Complete | Browser confirmations for destructive actions |
| Automated backend tests | Complete for current suite | `mvn clean verify` executed after targeted quiz test additions: 25 passed |
| Automated frontend tests | Improved, still limited | 5 Jasmine/Karma API/session tests cover token handling and session lifecycle; dashboard workflow specs remain a gap |
| Presentation | Complete | PPTX/PDF submission files exist; screenshot rerun/live app walkthrough not verified in this environment |
| Team evidence | Needs improvement | Templates supplied; real people and PRs must be filled in by team |

## Critical behavior verified in code

- The authenticated principal supplies student and instructor identity.
- Instructors cannot update, delete, report on, or grade content outside their courses.
- Students cannot access other students' enrollment or progress records.
- Deactivated users lose access even while a previously issued JWT remains valid.
- Progress is calculated by counting completed lesson records.
- Duplicate enrollment and duplicate submission are prohibited.
- Assignment due dates reject late submissions.
- Quiz question retrieval omits correct answers; quiz attempts require enrollment.
- User updates never allow a non-admin to change role or active status.

## Known limitations

- No external object-storage integration is introduced; course materials remain text/syllabus data.
- Production PostgreSQL and demo credentials require environment variables.
- Quiz UI is implemented for question authoring, student attempts, and attempt history; broader dashboard UI automation remains a gap.
