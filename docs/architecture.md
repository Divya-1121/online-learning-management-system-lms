# GU_LMS Architecture and Design

## Problem and solution

GU_LMS provides one learning workspace for three roles: administrators manage the platform, instructors manage courses and grading, and students enroll, complete lessons, and submit work.

## Architecture

```mermaid
flowchart LR
    UI[Angular 18 dashboard] -->|JSON REST + Bearer JWT| SEC[Spring Security filter chain]
    SEC -->|authenticated + role checked| API[ApiController]
    API --> SERVICE[LmsService: validation, business rules, transactions]
    SERVICE --> JPA[Spring Data JPA repositories - CRUD]
    SERVICE --> JDBC[ReportingJdbcRepository - SQL reports]
    API --> HEALTH[JdbcHealthService]
    JPA --> DB[(PostgreSQL)]
    JDBC --> DB
    HEALTH --> DB
    FLYWAY[Flyway migrations] -->|owns schema| DB
```

## Authentication and authorization

```mermaid
sequenceDiagram
    participant S as Student
    participant A as Angular UI
    participant F as Spring Security
    participant C as ApiController
    participant D as Database
    S->>A: Sign in
    A->>C: POST /api/auth/login (public)
    C->>D: Load user, BCrypt-verify password
    C-->>A: Signed JWT (HS256) + user profile
    S->>A: Enroll / complete lesson
    A->>F: Request with Authorization: Bearer token
    F->>F: Verify signature and expiry
    F->>D: Load user, reject if missing or inactive, map role
    F->>C: @PreAuthorize role rule, then handler
    C->>D: Transactional write for the authenticated user
    C-->>A: Result
```

## Design decisions

- **Spring Security, stateless JWT.** The security filter chain is the single entry point for authentication. Tokens are signed with an HMAC secret supplied through the environment. The user and role are reloaded from the database on every request, so disabling an account or changing a role is effective immediately. Authorization is declared next to each endpoint with `@PreAuthorize`.
- **No built-in credentials.** Database credentials and the signing secret have no defaults and the app fails fast without them. The first administrator is created from environment variables; sample accounts exist only under the opt-in `demo` profile with a runtime-supplied password.
- **JPA for CRUD, JDBC for reporting.** JPA handles entity CRUD and transaction boundaries. `ReportingJdbcRepository` uses `NamedParameterJdbcTemplate` with parameterised SQL (`JOIN`, `GROUP BY`, aggregate functions) so analytics are computed in the database rather than by loading tables into memory. `JdbcHealthService` checks raw JDBC connectivity and reports the applied Flyway version.
- **Flyway owns the schema.** Versioned SQL migrations create and evolve the schema; Hibernate runs with `ddl-auto=validate`, so a mismatch between entities and migrations fails at start-up. The migrations use portable SQL so the same files run on PostgreSQL and on H2 in tests.
- **Server-side identity.** Write endpoints take the student or user id from the authenticated principal, not from the request body.
- **Tests and CI.** MockMvc integration tests exercise the real security chain and migrations; GitHub Actions runs them with the frontend build.
