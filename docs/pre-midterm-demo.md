# Demonstration Guide

Start the application as described in `README.md`. Sign in as the bootstrap administrator, or start with `SPRING_PROFILES_ACTIVE=demo` and `LMS_DEMO_PASSWORD` set to use the sample accounts (`admin@gu-lms.com`, `instructor@gu-lms.com`, `student@gu-lms.com`).

## Student

1. Register a new account (or sign in as `student@gu-lms.com` with the demo profile).
2. Browse the course catalog and enroll in a course.
3. Open **My learning**, open the enrolled course, and complete lessons.
4. Open **Assignments**, submit work, and confirm the activity entry.

## Instructor

1. Sign in as the instructor (created by the admin, or `instructor@gu-lms.com` in demo mode).
2. Create a course and an assignment.
3. Select the assignment, view submissions, and save a grade and feedback.
4. Review the instructor analytics and enrollment count.

## Administrator

1. Sign in as the administrator.
2. Create, edit, deactivate and delete users and courses.
3. Review platform analytics, activity, and settings.
4. Confirm unauthorized role access returns HTTP 401/403.

## API evidence

- `POST /api/auth/login` returns a signed JWT; calls without it return 401, calls with the wrong role return 403.
- `GET /api/health/database` demonstrates direct JDBC connectivity and the applied Flyway schema version.
- `GET /api/analytics/overview` and `GET /api/reports/**` are computed with SQL aggregation through `NamedParameterJdbcTemplate`.
- `mvn verify` in `backend/` runs the automated tests.
