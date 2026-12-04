package com.lms;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * REST API. Authentication is handled by Spring Security's JWT resource server (see {@link
 * SecurityConfig}); authorization is declared per endpoint with {@code @PreAuthorize}. Identity for
 * write operations always comes from the authenticated user, never from the request body.
 */
@RestController
@RequestMapping("/api")
public class ApiController {
    private final LmsService lms;
    private final TokenService tokens;
    private final JdbcHealthService jdbcHealth;

    ApiController(LmsService lms, TokenService tokens, JdbcHealthService jdbcHealth) {
        this.lms = lms;
        this.tokens = tokens;
        this.jdbcHealth = jdbcHealth;
    }

    // ---- Authentication (public) ----

    @PostMapping("/auth/login")
    public Map<String, Object> login(@RequestBody Map<String, String> body) {
        User user =
                lms.authenticate(
                        body.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT),
                        body.get("password"));
        return authResponse(user);
    }

    @PostMapping("/auth/register")
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> body) {
        User user =
                lms.register(
                        body.getOrDefault("name", "").trim(),
                        body.getOrDefault("email", "").trim().toLowerCase(Locale.ROOT),
                        body.get("password"));
        return ResponseEntity.status(HttpStatus.CREATED).body(authResponse(user));
    }

    /** Tokens are stateless, so logout is completed by the client discarding its token. */
    @PostMapping("/auth/logout")
    public Map<String, String> logout() {
        return Map.of("message", "Logged out successfully");
    }

    @GetMapping("/health/database")
    public Map<String, Object> databaseHealth() {
        return jdbcHealth.check();
    }

    // ---- Users (admin) ----

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/users")
    public List<Map<String, Object>> allUsers() {
        return lms.allUsers().stream().map(this::userView).toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/users")
    public Map<String, Object> createUser(@RequestBody Map<String, Object> body) {
        return userView(
                lms.createUser(
                        (String) body.get("name"),
                        String.valueOf(body.getOrDefault("email", "")).toLowerCase(Locale.ROOT),
                        String.valueOf(body.getOrDefault("password", "")),
                        role(body.getOrDefault("role", "STUDENT"))));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/users/{id}")
    public Map<String, Object> updateUser(
            @PathVariable Long id, @RequestBody Map<String, Object> body) {
        return userView(lms.updateUser(id, body));
    }

    @PreAuthorize("hasRole('ADMIN')")
    @DeleteMapping("/users/{id}")
    public Map<String, String> deleteUser(@PathVariable Long id) {
        lms.deleteUser(id);
        return Map.of("message", "User deleted successfully");
    }

    @PutMapping("/users/me")
    public Map<String, Object> updateOwnProfile(
            @RequestBody Map<String, Object> body, Authentication authentication) {
        return userView(lms.updateOwnProfile(me(authentication), body));
    }

    // ---- Courses ----

    @GetMapping("/courses")
    public List<Course> allCourses() {
        return lms.allCourses();
    }

    @GetMapping("/courses/{id}")
    public Course course(@PathVariable Long id) {
        return lms.course(id);
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @PostMapping("/courses")
    public Course createCourse(@RequestBody Map<String, Object> body, Authentication authentication) {
        return lms.createCourse(body, me(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @PutMapping("/courses/{id}")
    public Course updateCourse(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.updateCourse(id, body, me(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @DeleteMapping("/courses/{id}")
    public Map<String, String> deleteCourse(
            @PathVariable Long id, Authentication authentication) {
        lms.deleteCourse(id, me(authentication));
        return Map.of("message", "Course deleted successfully");
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @PostMapping("/courses/{courseId}/lessons")
    public Lesson createLesson(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.createLesson(courseId, body, me(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @PutMapping("/lessons/{lessonId}")
    public Lesson updateLesson(
            @PathVariable Long lessonId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.updateLesson(lessonId, body, me(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @DeleteMapping("/lessons/{lessonId}")
    public Map<String, String> deleteLesson(
            @PathVariable Long lessonId, Authentication authentication) {
        lms.deleteLesson(lessonId, me(authentication));
        return Map.of("message", "Lesson deleted successfully");
    }

    // ---- Enrolment and learning (student) ----

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/enrollments")
    public Enrollment enroll(@RequestBody Map<String, Object> body, Authentication authentication) {
        return lms.enroll(me(authentication).getId(), number(body, "courseId"));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/students/{studentId}/enrollments")
    public List<Enrollment> studentEnrollments(
            @PathVariable Long studentId, Authentication authentication) {
        requireSelf(studentId, me(authentication));
        return lms.studentEnrollments(studentId);
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PatchMapping("/enrollments/{id}/progress")
    public Enrollment progress(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        throw new ResponseStatusException(
                HttpStatus.GONE, "Progress is calculated from completed lessons");
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @GetMapping("/courses/{courseId}/enrollments/count")
    public Map<String, Object> enrollmentCount(
            @PathVariable Long courseId, Authentication authentication) {
        lms.requireCourseOwnershipForActor(courseId, me(authentication));
        return Map.of("courseId", courseId, "count", lms.enrollmentCount(courseId));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/students/{studentId}/courses/{courseId}/lessons")
    public List<Map<String, Object>> learningLessons(
            @PathVariable Long studentId,
            @PathVariable Long courseId,
            Authentication authentication) {
        requireSelf(studentId, me(authentication));
        return lms.learningLessons(studentId, courseId);
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/lessons/{lessonId}/complete")
    public Map<String, Object> completeLesson(
            @PathVariable Long lessonId, Authentication authentication) {
        return lms.completeLesson(me(authentication).getId(), lessonId);
    }

    // ---- Assignments ----

    @GetMapping("/courses/{courseId}/assignments")
    public List<Assignment> courseAssignments(@PathVariable Long courseId) {
        return lms.courseAssignments(courseId);
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PostMapping("/assignments")
    public Assignment createAssignment(
            @RequestBody Map<String, Object> body, Authentication authentication) {
        return lms.createAssignment(body, me(authentication));
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PutMapping("/assignments/{assignmentId}")
    public Assignment updateAssignment(
            @PathVariable Long assignmentId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.updateAssignment(assignmentId, body, me(authentication));
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @DeleteMapping("/assignments/{assignmentId}")
    public Map<String, String> deleteAssignment(
            @PathVariable Long assignmentId, Authentication authentication) {
        lms.deleteAssignment(assignmentId, me(authentication));
        return Map.of("message", "Assignment deleted successfully");
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/submissions")
    public Submission submit(@RequestBody Map<String, Object> body, Authentication authentication) {
        return lms.submit(me(authentication), body);
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @GetMapping("/assignments/{assignmentId}/submissions")
    public List<Submission> assignmentSubmissions(
            @PathVariable Long assignmentId, Authentication authentication) {
        return lms.assignmentSubmissions(assignmentId, me(authentication));
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PatchMapping("/submissions/{id}/grade")
    public Submission grade(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.grade(id, body, me(authentication));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/students/{studentId}/submissions")
    public List<Submission> studentSubmissions(
            @PathVariable Long studentId, Authentication authentication) {
        requireSelf(studentId, me(authentication));
        return lms.studentSubmissions(studentId);
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PostMapping("/courses/{courseId}/quizzes")
    public Quiz createQuiz(
            @PathVariable Long courseId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.createQuiz(courseId, body, me(authentication));
    }

    @GetMapping("/courses/{courseId}/quizzes")
    public List<Quiz> courseQuizzes(@PathVariable Long courseId) {
        return lms.courseQuizzes(courseId);
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @PostMapping("/quizzes/{quizId}/questions")
    public QuizQuestion addQuizQuestion(
            @PathVariable Long quizId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.addQuizQuestion(quizId, body, me(authentication));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/quizzes/{quizId}/questions")
    public List<Map<String, Object>> quizQuestions(
            @PathVariable Long quizId, Authentication authentication) {
        return lms.quizQuestionsForStudent(quizId, me(authentication));
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @GetMapping("/quizzes/{quizId}/questions/manage")
    public List<Map<String, Object>> quizQuestionsForInstructor(
            @PathVariable Long quizId, Authentication authentication) {
        return lms.quizQuestionsForInstructor(quizId, me(authentication));
    }

    @PreAuthorize("hasRole('INSTRUCTOR')")
    @DeleteMapping("/quizzes/{quizId}/questions/{questionId}")
    public ResponseEntity<Void> deleteQuizQuestion(
            @PathVariable Long quizId,
            @PathVariable Long questionId,
            Authentication authentication) {
        lms.deleteQuizQuestion(quizId, questionId, me(authentication));
        return ResponseEntity.noContent().build();
    }

    @PreAuthorize("hasRole('STUDENT')")
    @PostMapping("/quizzes/{quizId}/attempt")
    public QuizAttempt submitQuiz(
            @PathVariable Long quizId,
            @RequestBody Map<String, Object> body,
            Authentication authentication) {
        return lms.submitQuiz(quizId, body, me(authentication));
    }

    @PreAuthorize("hasRole('STUDENT')")
    @GetMapping("/quizzes/{quizId}/attempts")
    public List<QuizAttempt> quizHistory(
            @PathVariable Long quizId, Authentication authentication) {
        return lms.quizHistory(quizId, me(authentication));
    }

    // ---- Analytics and JDBC reports ----

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @GetMapping("/analytics/overview")
    public Map<String, Object> analytics(
            @RequestParam(required = false) Long instructorId, Authentication authentication) {
        return lms.analytics(instructorScope(instructorId, me(authentication)));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @GetMapping("/reports/courses")
    public List<Map<String, Object>> courseReport(
            @RequestParam(required = false) Long instructorId, Authentication authentication) {
        return lms.courseReport(instructorScope(instructorId, me(authentication)));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR')")
    @GetMapping("/reports/courses/{courseId}/assignments")
    public List<Map<String, Object>> assignmentReport(
            @PathVariable Long courseId, Authentication authentication) {
        return lms.assignmentReport(courseId, me(authentication));
    }

    @PreAuthorize("hasAnyRole('ADMIN','INSTRUCTOR','STUDENT')")
    @GetMapping("/reports/students/{studentId}/progress")
    public List<Map<String, Object>> studentProgress(
            @PathVariable Long studentId, Authentication authentication) {
        User user = me(authentication);
        if (user.getRole() == Role.STUDENT) requireSelf(studentId, user);
        return lms.studentProgress(studentId);
    }

    // ---- Settings and activity ----

    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping("/settings")
    public PlatformSettings settings() {
        return lms.getSettings();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/settings")
    public PlatformSettings updateSettings(@RequestBody Map<String, Object> values) {
        return lms.updateSettings(values);
    }

    @GetMapping("/activity")
    public List<Map<String, Object>> activity() {
        return lms.activity();
    }

    // ---- Helpers ----

    private static User me(Authentication authentication) {
        return ((LmsAuthentication) authentication).user();
    }

    /** Instructors only ever see their own data; admins may optionally filter by instructor. */
    private static Long instructorScope(Long requested, User user) {
        return user.getRole() == Role.INSTRUCTOR ? user.getId() : requested;
    }

    private Map<String, Object> authResponse(User user) {
        return Map.of("token", tokens.issue(user), "user", userView(user));
    }

    private Map<String, Object> userView(User user) {
        return Map.of(
                "id",
                user.getId(),
                "name",
                user.getName(),
                "email",
                user.getEmail(),
                "role",
                user.getRole().name(),
                "active",
                user.isActive());
    }

    private static Long number(Map<String, Object> values, String key) {
        try {
            if (values.get(key) == null) throw new IllegalArgumentException();
            return Long.valueOf(values.get(key).toString());
        } catch (Exception ex) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, key + " is required and numeric");
        }
    }

    private static Role role(Object value) {
        try {
            return Role.valueOf(value.toString().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }
    }

    private static void requireSelf(Long requestedId, User authenticated) {
        if (!Objects.equals(requestedId, authenticated.getId()))
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You can only access your own learning data");
    }
}
