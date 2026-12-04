# PROJECT: GU LMS – Online Learning Management System
## Complete Development, Audit, Enhancement and Review 2 Submission

You are acting as a senior full-stack software engineer, software architect, UI/UX designer, database engineer, QA engineer, and technical documentation specialist.

Your responsibility is to take my existing Online Learning Management System project and bring it to a complete, polished, fully functional, production-quality state suitable for my university's Review 2 evaluation.

I do not want a superficial code review, suggestions, or a development plan that stops halfway.

I want you to inspect the entire existing project, identify everything that is incomplete, implement the necessary improvements, test everything, and prepare the final submission materials.

**DO NOT STOP AFTER ANALYSIS. ACTUALLY IMPLEMENT THE IMPROVEMENTS.**

---

# 1. REFERENCE MATERIALS

I have provided the following reference documents:

1. `70 Live Project Topic - 3rd Sem SCSE- 2029 Passout.pdf`
2. Review 2 guidelines and marking rubric image.
3. The existing project source code in the repository.

Read the reference documents before making development decisions.

Our assigned project is:

**Project 1: Online Learning Management System (LMS)**

From the official project description:

The objective is to create an online learning management system where:
- Instructors can create and manage courses.
- Students can enroll in and complete courses.
- Administrators can oversee the entire system.
- Each user type has a dedicated dashboard.

The application must support the following three roles:

### ADMIN
- User management.
- Course management.
- Performance analytics.
- System settings.
- System activity monitoring.

### INSTRUCTOR
- Course creation and management.
- Course material management.
- Quiz and assignment management.
- Assignment grading.
- Student performance monitoring.
- Course enrollment statistics.
- Feedback management.

### STUDENT
- Course enrollment.
- Course material access.
- Assignment submission.
- Progress tracking.
- Grades and feedback.
- Personal dashboard.

The dashboards must expose functionality appropriate to each role.

Use the official project description as the functional baseline.

Do not silently remove requirements or replace them with unrelated features.

---

# 2. REVIEW 2 REQUIREMENTS

Review 2 focuses on the following:

- Project structure.
- Database design.
- Database connectivity.
- User interface design.
- UI aesthetics.
- Responsiveness.
- Code quality.
- Testing.
- Teamwork and collaboration.
- Innovation and extra effort.

The submission requires:

### Presentation
A professional presentation explaining the project, implementation, architecture, database, UI, and functionality.

Include relevant screenshots, diagrams, and evidence.

### GitHub Repository
The repository must:
- Be properly organized.
- Contain complete source code.
- Include a meaningful README.
- Explain prerequisites and setup.
- Explain database configuration.
- Explain how to run the application.
- Be accessible to reviewers.

### Code Quality
Code should be:
- Modular.
- Readable.
- Properly structured.
- Maintainable.
- Well documented where appropriate.
- Tested.

---

# 3. OFFICIAL MARKING RUBRIC

The project is evaluated under the JAVA WEB-BASED PROJECTS marking rubric.

The Review 2 marks are:

| Category | Marks |
|---|---:|
| Code Quality & Testing | 10 |
| Teamwork & Collaboration | 5 |
| Innovation / Extra Effort | 2 |
| TOTAL | 17 |

The complete marking document also shows Review 1:

| Category | Marks |
|---|---:|
| Problem Understanding & Solution Design | 8 |
| Core Java Concepts | 10 |
| Database Integration (JDBC) | 8 |
| Servlets & Web Integration | 7 |
| TOTAL | 33 |

Review 1 and Review 2 together account for 50 marks.

IMPORTANT:

Review 2 is the immediate priority, but do not unnecessarily damage or remove anything already implemented for Review 1.

The application is a Java WEB-BASED project, so follow the web-based marking rubric, not the separate Java GUI rubric.

---

# 4. EXISTING PROJECT TECHNOLOGY STACK

The repository already contains a full-stack application.

Preserve and improve the existing architecture.

### Frontend
- Angular 18.
- TypeScript.
- RxJS.
- Angular Router.
- Responsive CSS.

### Backend
- Java 25.
- Spring Boot 3.5.
- Spring Web.
- Spring Data JPA.
- Spring Security.
- JWT authentication.
- Bean Validation.
- Spring JDBC.

### Database
- PostgreSQL 16.
- Flyway migrations.

### Testing
- JUnit 5.
- Spring Boot Test.
- MockMvc.
- H2 integration testing.
- GitHub Actions.

Do not unnecessarily migrate to another framework or rewrite the project in a different programming language.

Do not replace working components merely for stylistic reasons.

---

# 5. PHASE ONE: COMPLETE PROJECT AUDIT

Before changing code, inspect the entire repository.

Read:
- README.md
- Architecture documentation.
- Database documentation.
- Review 1 change documentation.
- Backend source code.
- Frontend source code.
- Database migrations.
- Existing automated tests.
- Configuration files.
- GitHub Actions workflows.

Create a complete inventory of implemented functionality.

For every major feature, determine:

1. Is the frontend implemented?
2. Is the backend API implemented?
3. Is database persistence implemented?
4. Is authentication and authorization correct?
5. Does the feature work end to end?
6. Are errors handled properly?
7. Is it tested?
8. Is it responsive?

Identify:
- Incomplete functionality.
- Broken buttons.
- Placeholder functionality.
- Hardcoded sample data.
- Missing CRUD operations.
- Missing API integrations.
- Incorrect database relationships.
- Validation problems.
- Security weaknesses.
- UI inconsistencies.
- Missing error and loading states.
- Missing tests.
- Incomplete documentation.

Create a checklist in:

`docs/review-2-audit.md`

Give every feature one of these statuses:

- Complete.
- Partially implemented.
- Missing.
- Broken.
- Needs improvement.

Do not assume something works simply because a component or endpoint exists.

---

# 6. PHASE TWO: BACKEND DEVELOPMENT

Thoroughly inspect the existing Spring Boot application.

Improve the backend without breaking existing functionality.

## Authentication and security

Ensure:
- Secure registration.
- Login and logout.
- Password hashing using BCrypt.
- JWT authentication.
- Correct token validation.
- Role-based authorization.
- Protected endpoints.
- Inactive users cannot authenticate.
- Students cannot access administrative functionality.
- Instructors cannot modify courses belonging to other instructors.
- Students cannot access another student's private submissions or progress.
- Input validation is enforced server-side.

Never trust role information or ownership IDs supplied by the frontend.

## User management

Admin should be able to:
- Create users.
- View users.
- Edit users.
- Delete or deactivate users.
- Change roles where appropriate.
- Search and filter users.

Ensure these actions are persisted in PostgreSQL.

## Course management

Instructors should be able to:
- Create courses.
- Edit courses.
- Delete or archive courses.
- Add course descriptions.
- Manage course materials.
- Organize lessons.
- Publish and unpublish courses.

Students should be able to:
- Browse available courses.
- Search courses.
- View course details.
- Enroll in courses.
- Access enrolled courses.

Prevent duplicate enrollment.

Enforce course ownership and enrollment permissions.

## Lesson and learning management

Implement or complete:
- Lesson creation.
- Lesson editing.
- Lesson ordering.
- Lesson content access.
- Lesson completion.
- Progress calculation.
- Course completion tracking.

Progress must be calculated from actual database records.

## Assignment management

Instructors should be able to:
- Create assignments.
- Set deadlines.
- Edit assignments.
- View submissions.
- Grade submissions.
- Provide feedback.

Students should be able to:
- View assignments.
- Submit work.
- View submission status.
- View grades.
- View instructor feedback.

Implement appropriate validation and deadline handling.

## Quiz functionality

Inspect existing quiz functionality.

Complete it if necessary:
- Quiz creation.
- Question management.
- Multiple-choice questions.
- Answer submission.
- Automatic grading.
- Quiz results.
- Student quiz history.

Do not introduce fake quiz functionality that only changes the UI.

## Analytics

Admin and instructor dashboards should display real database-derived metrics.

Implement or improve:
- Total users.
- Total students.
- Total instructors.
- Total courses.
- Total enrollments.
- Course completion rates.
- Assignment submission statistics.
- Average grades.
- Enrollment trends.
- Student progress.

Ensure instructor analytics are restricted to their own courses.

## Activity monitoring

Track important events:
- User creation.
- Course creation.
- Enrollment.
- Assignment submission.
- Assignment grading.
- Course completion.

Use persistent activity records where appropriate.

---

# 7. PHASE THREE: DATABASE DESIGN AND JDBC

Database integration is an important part of the university evaluation.

Inspect the current entity relationships, SQL migrations, and repositories.

Ensure the database is properly normalized and relational.

Verify relationships between:

- Users.
- Roles.
- Courses.
- Lessons.
- Enrollments.
- Assignments.
- Submissions.
- Quizzes.
- Quiz questions.
- Quiz attempts.
- Lesson completion.
- Activities.
- Platform settings.

Do not introduce duplicate tables or redundant relationships unnecessarily.

Requirements:

1. Primary keys.
2. Foreign keys.
3. Appropriate indexes.
4. Unique constraints.
5. NOT NULL constraints where necessary.
6. Correct cascade behavior.
7. Transaction management.
8. Database validation.
9. Consistent entity-to-table mappings.

Continue using Flyway for schema management.

Never modify an already-applied migration. Add new versioned migrations.

### JDBC requirement

The project must demonstrate genuine JDBC integration.

Inspect the existing `ReportingJdbcRepository`.

Improve direct SQL reporting where appropriate using:
- NamedParameterJdbcTemplate.
- Parameterized queries.
- JOIN operations.
- GROUP BY.
- Aggregate functions.
- Transactions where appropriate.

Avoid SQL injection.

Document the database design and JDBC implementation.

Create or update:

`docs/database-design.md`

Include a Mermaid ER diagram showing the important entities and relationships.

---

# 8. PHASE FOUR: FRONTEND AND UI/UX

This is extremely important.

The application must look like a polished modern SaaS learning management platform, not a basic university assignment.

Inspect every existing Angular component and improve the entire user experience.

## Overall design direction

Create a professional LMS interface inspired by modern education SaaS platforms.

Design characteristics:

- Clean and modern layout.
- Consistent typography.
- Professional color palette.
- Well-spaced cards.
- Clear navigation.
- Modern tables.
- Good visual hierarchy.
- Attractive dashboards.
- Consistent buttons and forms.
- Subtle animations.
- Proper icons.
- Accessible contrast.

Avoid excessive gradients, unnecessary animations, and clutter.

## Admin dashboard

Create a polished dashboard with:
- Statistics cards.
- User management.
- Course management.
- Analytics.
- Recent activities.
- System settings.
- Search and filters.

## Instructor dashboard

Include:
- Created courses.
- Course performance.
- Enrollment statistics.
- Assignment management.
- Submission grading.
- Student performance.
- Feedback.

## Student dashboard

Include:
- Enrolled courses.
- Learning progress.
- Course completion percentage.
- Upcoming assignments.
- Recent grades.
- Feedback.
- Continue learning section.

## Responsive design

Test at:

- 1440px desktop.
- 1024px laptop/tablet.
- 768px tablet.
- 390px mobile.
- 360px mobile.

Requirements:
- No horizontal page overflow.
- Responsive navigation.
- Mobile menu.
- Responsive cards.
- Responsive tables.
- Forms usable on mobile.
- Proper spacing and typography.
- Accessible interactive controls.

## UX requirements

Every action must provide appropriate feedback.

Implement:
- Loading indicators.
- Empty states.
- Error messages.
- Success notifications.
- Confirmation dialogs for destructive actions.
- Form validation.
- Disabled states.
- Search and filtering.
- Pagination where necessary.

Remove dead buttons and nonfunctional UI elements.

Do not use hardcoded frontend data when the application should be retrieving information from the backend.

---

# 9. PHASE FIVE: EXTRA FEATURES AND INNOVATION

The innovation category is worth 2 marks.

Implement a few meaningful enhancements that improve the LMS.

Prioritize:

1. Course progress visualization.
2. Learning analytics.
3. Assignment deadline reminders.
4. Course search and filtering.
5. Student achievement indicators.
6. Instructor performance reports.
7. Recent activity timeline.

You may add other useful improvements if they fit the existing architecture.

Do not overcomplicate the project with unnecessary integrations or expensive external services.

Every added feature must actually work.

---

# 10. PHASE SIX: TESTING AND CODE QUALITY

This section directly targets the 10 marks for Code Quality & Testing.

Inspect all existing tests.

Add missing tests and fix existing failures.

### Backend testing

Test:
- Authentication.
- Registration.
- Role-based access.
- User CRUD.
- Course CRUD.
- Course enrollment.
- Duplicate enrollment prevention.
- Lesson completion.
- Assignment submission.
- Assignment grading.
- Student ownership restrictions.
- Instructor course ownership.
- Analytics.
- Database migrations.
- Validation errors.
- Exception handling.

Use MockMvc integration tests where appropriate.

Test both successful and unsuccessful scenarios.

### Frontend testing

Add or improve tests for:
- Authentication.
- Route guards.
- API services.
- Forms.
- Dashboard components.
- Role-specific navigation.
- Error handling.

### Build verification

Run:

Backend:

`mvn clean verify`

Frontend:

`npm ci`

`npm run build`

Fix all compilation and build errors.

Do not claim tests passed unless you actually executed them.

---

# 11. PHASE SEVEN: TEAMWORK & COLLABORATION

This category carries 5 marks.

Prepare professional evidence of the development workflow.

Inspect the current Git repository and its history.

Create or improve:

- CONTRIBUTING.md
- README.md
- GitHub pull request template.
- Issue templates where appropriate.
- GitHub Actions CI workflow.

Document a reasonable team collaboration workflow:

- Frontend development.
- Backend development.
- Database development.
- Testing and integration.
- Documentation.

Include a contribution matrix template with columns for:

| Team Member | Responsibility | Modules | Contribution |
|---|---|---|---|

IMPORTANT:

Do not fabricate team members, Git commits, pull requests, or contributions.

If information is unavailable, create a template for us to fill in.

The GitHub repository should demonstrate organized collaborative development.

---

# 12. PHASE EIGHT: DOCUMENTATION

Update the project documentation comprehensively.

The README must include:

1. Project introduction.
2. Problem statement.
3. Objectives.
4. Features.
5. User roles.
6. Technology stack.
7. System architecture.
8. Database design.
9. Database connectivity.
10. Authentication and authorization.
11. Project structure.
12. Prerequisites.
13. Installation instructions.
14. Environment configuration.
15. Database setup.
16. Running the backend.
17. Running the frontend.
18. Testing instructions.
19. Screenshots.
20. API overview.
21. Team contribution information.

Ensure all commands work on Windows where possible.

Do not expose secrets or real passwords.

---

# 13. PHASE NINE: REVIEW 2 PRESENTATION

Create a professional presentation for university submission.

Save it under:

`submission/Review-2-Presentation.pptx`

Target approximately 12–15 slides.

Suggested structure:

1. Title slide.
2. Project introduction.
3. Problem statement.
4. Objectives and proposed solution.
5. User roles and functionalities.
6. Technology stack.
7. System architecture.
8. Database design and ER diagram.
9. JDBC and database connectivity.
10. Authentication and security.
11. Admin dashboard.
12. Instructor dashboard.
13. Student dashboard.
14. Testing, code quality, teamwork and innovation.
15. Conclusion and GitHub repository.

Use actual screenshots from the application.

Include real architecture and database diagrams.

Do not fabricate screenshots or claim features that have not been implemented.

If screenshots are missing, run the application and capture genuine screenshots where possible.

Use a professional academic presentation design.

Also generate a PDF version:

`submission/Review-2-Presentation.pdf`

---

# 14. PHASE TEN: FINAL QUALITY ASSURANCE

Before declaring the project complete:

1. Run the database.
2. Run the backend.
3. Run the frontend.
4. Verify login.
5. Verify all three roles.
6. Test major user workflows.
7. Test database persistence.
8. Verify authorization restrictions.
9. Test responsive layouts.
10. Run automated tests.
11. Run production builds.
12. Inspect application logs.
13. Check for broken routes.
14. Check for console errors.
15. Check for placeholder content.
16. Verify documentation.
17. Verify presentation files.

Fix problems discovered during this process.

Do not simply document known defects and leave them unresolved.

If an issue cannot be resolved because of a missing external dependency, credential, or unavailable service, explain exactly what is blocking it.

---

# 15. STRICT DEVELOPMENT RULES

Follow these rules throughout development:

- Do not stop after producing an audit.
- Do not ask me to approve every individual implementation step.
- Do not rewrite the application unnecessarily.
- Preserve existing working functionality.
- Do not delete useful existing features.
- Do not introduce fake functionality.
- Do not use hardcoded production credentials.
- Do not expose secrets.
- Do not fabricate testing results.
- Do not fabricate GitHub collaboration evidence.
- Do not silently ignore failing tests.
- Do not leave unfinished TODOs in critical functionality.
- Keep the application runnable.
- Keep the code modular and maintainable.
- Prefer real database persistence over local mock data.
- Follow the existing architectural conventions unless there is a strong reason to improve them.

You have permission to make necessary changes throughout the project.

You should work autonomously and make sensible engineering decisions.

If a feature already works correctly, preserve it rather than rebuilding it.

If a feature is partially implemented, finish it.

If a feature is missing and required by the official specification, implement it.

---

# 16. FINAL DELIVERABLES

At the end, I expect:

1. Fully improved and functional LMS source code.
2. Working Angular frontend.
3. Working Spring Boot backend.
4. Proper PostgreSQL integration.
5. Complete database migrations.
6. Secure role-based authentication.
7. Functional Admin dashboard.
8. Functional Instructor dashboard.
9. Functional Student dashboard.
10. Complete core LMS workflows.
11. Improved responsive UI.
12. Backend and frontend tests.
13. Successful production builds.
14. Updated README.
15. Architecture documentation.
16. Database ER diagram.
17. Review 2 audit report.
18. Team contribution documentation.
19. Review 2 PowerPoint presentation.
20. Review 2 PDF presentation.
21. Final testing report.

Create a final report at:

`docs/REVIEW-2-FINAL-REPORT.md`

The report must contain:

- Features completed.
- Files created or modified.
- Database changes.
- Security improvements.
- UI improvements.
- Tests executed and their actual results.
- Build results.
- Remaining limitations, if any.
- Instructions for running the final application.
- How the project addresses each of the three Review 2 marking categories.

---

# FINAL INSTRUCTION

Start by inspecting the entire repository and the provided reference materials.

Then proceed through the implementation phases.

You are not finished when the code looks good.

You are finished only when the application builds, the implemented functionality works, the database integration is verified, the tests have been executed, and the Review 2 submission materials are prepared.

**GO ALL IN. COMPLETE THE PROJECT TO THE HIGHEST PRACTICAL STANDARD.**