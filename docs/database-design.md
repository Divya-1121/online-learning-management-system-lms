# Database design

PostgreSQL 16 schema, created and versioned by Flyway (`backend/src/main/resources/db/migration`).
Hibernate only validates it (`ddl-auto=validate`), so entities and tables cannot drift apart.

## Entity-relationship diagram

```mermaid
erDiagram
    USERS ||--o{ COURSE : "teaches (instructor_id)"
    USERS ||--o{ ENROLLMENT : "enrolls (student_id)"
    COURSE ||--o{ ENROLLMENT : "has"
    COURSE ||--o{ COURSE_LESSONS : "contains"
    COURSE ||--o{ ASSIGNMENT : "sets"
    ASSIGNMENT ||--o{ SUBMISSION : "receives"
    COURSE ||--o{ QUIZ : "contains"
    QUIZ ||--o{ QUIZ_QUESTION : "has"
    QUIZ ||--o{ QUIZ_ATTEMPT : "records"
    USERS ||--o{ SUBMISSION : "submits (student_id)"
    USERS ||--o{ LESSON_COMPLETIONS : "completes"
    COURSE_LESSONS ||--o{ LESSON_COMPLETIONS : "completed as"

    USERS {
        bigint id PK
        varchar email UK
        varchar password "BCrypt hash"
        varchar role "ADMIN | INSTRUCTOR | STUDENT"
        boolean active
    }
    COURSE {
        bigint id PK
        varchar title
        bigint instructor_id "application relationship"
        boolean published
    }
    ENROLLMENT {
        bigint id PK
        bigint student_id "application relationship"
        bigint course_id "application relationship"
        int progress "0-100"
        varchar status
    }
    COURSE_LESSONS {
        bigint id PK
        bigint course_id "application relationship"
        int lesson_order
    }
    LESSON_COMPLETIONS {
        bigint id PK
        bigint student_id "application relationship"
        bigint lesson_id "application relationship"
    }
    ASSIGNMENT {
        bigint id PK
        bigint course_id "application relationship"
        int points
    }
    SUBMISSION {
        bigint id PK
        bigint assignment_id "application relationship"
        bigint student_id "application relationship"
        int grade "NULL until graded"
    }
    QUIZ {
        bigint id PK
        bigint course_id "application relationship"
        varchar title
    }
    QUIZ_QUESTION {
        bigint id PK
        bigint quiz_id "application relationship"
        varchar prompt
        int correct_option
    }
    QUIZ_ATTEMPT {
        bigint id PK
        bigint quiz_id "application relationship"
        bigint student_id "application relationship"
        int score
        int total_questions
    }
    ACTIVITY {
        bigint id PK
        varchar type
        timestamp created_at
    }
    PLATFORM_SETTINGS {
        bigint id PK "always 1"
        varchar platform_name
    }
```

`ACTIVITY` (feed) and `PLATFORM_SETTINGS` (single row) have no relationships.

## Tables

| Table | Purpose | Key constraints / indexes |
| --- | --- | --- |
| `users` | Accounts for all roles | unique `email` |
| `course` | Courses | index `instructor_id` |
| `enrollment` | Student <-> course, with progress | unique (`student_id`, `course_id`); index `course_id`, `enrolled_at` |
| `course_lessons` | Ordered lessons of a course | unique (`course_id`, `lesson_order`) |
| `lesson_completions` | Which student finished which lesson | unique (`student_id`, `lesson_id`) |
| `assignment` | Work set for a course | index `course_id` |
| `submission` | Student answers and grades | index `assignment_id` |
| `quiz` | Quizzes belonging to courses | index `course_id` |
| `quiz_question` | Multiple-choice question text/options and correct option | index `quiz_id` |
| `quiz_attempt` | Student quiz results | index (`quiz_id`, `student_id`) |
| `activity` | Activity feed | index `created_at` |
| `platform_settings` | Platform configuration (one row) | primary key `id` |

## Design notes

- **Progress is derived, not typed in.** `enrollment.progress` is recalculated from `lesson_completions` whenever a lesson is completed, so a student cannot set an arbitrary value.
- **Uniqueness is enforced by the database**, not only in code: double enrollment and double lesson completion are impossible even under concurrent requests.
- **Denormalized names** (`course.instructor_name`, `enrollment.course_title`, `submission.student_name`) keep list screens join-free. Trade-off: renaming a user or course does not update old rows.
- **Foreign key constraints are not declared yet.** IDs shown as relationships are enforced by application checks, not SQL foreign keys. Delete policy needs definition before introducing constraints/cascades.

- **Review 2 integrity rules.** `V3` adds a unique `(assignment_id, student_id)` submission index and lookup indexes for published courses, assignment deadlines, student submissions, and lesson completion.
- **Quiz schema.** `V4` adds quiz, question and attempt tables plus lookup indexes. These tables also currently use application-enforced relationships rather than SQL foreign keys.

## Database connectivity

| Layer | Technology | Used for |
| --- | --- | --- |
| Connection pool | HikariCP (Spring Boot default) configured from `DATABASE_URL` / `DATABASE_USERNAME` / `DATABASE_PASSWORD` | all access |
| Schema | Flyway | create and version tables at start-up |
| CRUD | Spring Data JPA / Hibernate | users, courses, enrollments, assignments, submissions, lessons |
| Reporting | `NamedParameterJdbcTemplate` (`ReportingJdbcRepository`) | analytics, course/assignment/progress reports |
| Health | `JdbcTemplate` (`JdbcHealthService`) | `GET /api/health/database` |
