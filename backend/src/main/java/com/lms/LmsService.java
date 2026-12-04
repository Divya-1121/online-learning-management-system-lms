package com.lms;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.*;

/**
 * Business logic for the LMS: validation, ownership rules and transactions.
 *
 * <p>Entity CRUD goes through the Spring Data JPA repositories; read-only analytics and reports are
 * delegated to {@link ReportingJdbcRepository}. Controllers stay thin and call only this class.
 */
@Service
class LmsService {
    private final UserRepository users;
    private final CourseRepository courses;
    private final EnrollmentRepository enrollments;
    private final AssignmentRepository assignments;
    private final SubmissionRepository submissions;
    private final SettingsRepository settings;
    private final ActivityRepository activities;
    private final LessonRepository lessons;
    private final LessonCompletionRepository completions;
    private final PasswordEncoder passwordEncoder;
    private final ReportingJdbcRepository reporting;
    private final QuizRepository quizzes;
    private final QuizQuestionRepository quizQuestions;
    private final QuizAttemptRepository quizAttempts;
    private final ObjectMapper objectMapper;

    LmsService(
            UserRepository users,
            CourseRepository courses,
            EnrollmentRepository enrollments,
            AssignmentRepository assignments,
            SubmissionRepository submissions,
            SettingsRepository settings,
            ActivityRepository activities,
            LessonRepository lessons,
            LessonCompletionRepository completions,
            PasswordEncoder passwordEncoder,
            ReportingJdbcRepository reporting,
            QuizRepository quizzes,
            QuizQuestionRepository quizQuestions,
            QuizAttemptRepository quizAttempts,
            ObjectMapper objectMapper) {
        this.users = users;
        this.courses = courses;
        this.enrollments = enrollments;
        this.assignments = assignments;
        this.submissions = submissions;
        this.settings = settings;
        this.activities = activities;
        this.lessons = lessons;
        this.completions = completions;
        this.passwordEncoder = passwordEncoder;
        this.reporting = reporting;
        this.quizzes = quizzes;
        this.quizQuestions = quizQuestions;
        this.quizAttempts = quizAttempts;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    User authenticate(String email, String rawPassword) {
        User user = users.findByEmail(email).orElse(null);
        if (user == null
                || !user.isActive()
                || rawPassword == null
                || !matchesPassword(user, rawPassword))
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        return user;
    }

    @Transactional
    User register(String name, String email, String password) {
        requireText(name, "name", 100);
        requireEmail(email);
        requirePassword(password);
        if (users.findByEmail(email).isPresent())
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "An account with this email already exists");
        return users.save(new User(name, email, passwordEncoder.encode(password), Role.STUDENT));
    }

    @Transactional(readOnly = true)
    List<User> allUsers() {
        return users.findAll();
    }

    @Transactional
    User createUser(String name, String email, String password, Role role) {
        requireText(name, "name", 100);
        requireEmail(email);
        requirePassword(password);
        if (users.findByEmail(email).isPresent())
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "An account with this email already exists");
        return users.save(new User(name, email, passwordEncoder.encode(password), role));
    }

    @Transactional
    User updateUser(Long id, Map<String, Object> values) {
        User user = users.findById(id).orElseThrow(() -> notFound("User not found"));
        if (values.containsKey("name")) {
            requireText((String) values.get("name"), "name", 100);
            user.setName((String) values.get("name"));
        }
        if (values.containsKey("email")) {
            requireEmail((String) values.get("email"));
            user.setEmail(((String) values.get("email")).toLowerCase(Locale.ROOT));
        }
        if (values.containsKey("role")) user.setRole(parseRole(values.get("role")));
        if (values.containsKey("active")) user.setActive(Boolean.TRUE.equals(values.get("active")));
        return users.save(user);
    }

    @Transactional
    User updateOwnProfile(User authenticated, Map<String, Object> values) {
        User user = users.findById(authenticated.getId())
                .orElseThrow(() -> notFound("User not found"));
        if (values.containsKey("name")) {
            requireText((String) values.get("name"), "name", 100);
            user.setName((String) values.get("name"));
        }
        if (values.containsKey("email")) {
            requireEmail((String) values.get("email"));
            String email = ((String) values.get("email")).toLowerCase(Locale.ROOT);
            if (!email.equals(user.getEmail()) && users.findByEmail(email).isPresent())
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
            user.setEmail(email);
        }
        return users.save(user);
    }

    @Transactional
    void deleteUser(Long id) {
        if (!users.existsById(id)) throw notFound("User not found");
        users.deleteById(id);
    }

    @Transactional(readOnly = true)
    List<Course> allCourses() {
        return courses.findAll();
    }

    @Transactional(readOnly = true)
    Course course(Long id) {
        return courses.findById(id).orElseThrow(() -> notFound("Course not found"));
    }

    @Transactional
    Course createCourse(Map<String, Object> values, User owner) {
        String title = text(values, "title", 150);
        String description = optionalText(values, "description", 4000);
        Long instructorId = owner.getRole() == Role.ADMIN
                ? number(values, "instructorId")
                : owner.getId();
        String instructorName = owner.getRole() == Role.ADMIN
                ? optionalText(values, "instructorName", 100)
                : owner.getName();
        if (instructorId == null) throw bad("instructorId is required");
        if (owner.getRole() == Role.ADMIN) {
            User instructor = users.findById(instructorId)
                    .orElseThrow(() -> bad("Instructor not found"));
            instructorName = instructor.getName();
        }
        return courses.save(
                new Course(
                        title,
                        description,
                        optionalText(values, "syllabus", 4000),
                        optionalText(values, "category", 80),
                        optionalText(values, "level", 40),
                        instructorId,
                        instructorName));
    }

    @Transactional
    Course updateCourse(Long id, Map<String, Object> values, User actor) {
        Course course = course(id);
        requireCourseOwnership(course, actor);
        if (values.containsKey("title")) course.setTitle(text(values, "title", 150));
        if (values.containsKey("description"))
            course.setDescription(optionalText(values, "description", 4000));
        if (values.containsKey("syllabus"))
            course.setSyllabus(optionalText(values, "syllabus", 4000));
        if (values.containsKey("category"))
            course.setCategory(optionalText(values, "category", 80));
        if (values.containsKey("level")) course.setLevel(optionalText(values, "level", 40));
        if (values.containsKey("published"))
            course.setPublished(Boolean.TRUE.equals(values.get("published")));
        return courses.save(course);
    }

    @Transactional
    void deleteCourse(Long id, User actor) {
        Course course = course(id);
        requireCourseOwnership(course, actor);
        courses.delete(course);
    }

    @Transactional
    Enrollment enroll(Long studentId, Long courseId) {
        if (studentId == null || courseId == null) throw bad("studentId and courseId are required");
        if (enrollments.findByStudentIdAndCourseId(studentId, courseId).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Already enrolled");
        Course course = course(courseId);
        Enrollment result =
                enrollments.save(new Enrollment(studentId, courseId, course.getTitle()));
        record("ENROLLMENT", "A student enrolled in " + course.getTitle());
        return result;
    }

    @Transactional
    Enrollment updateProgress(Long id, int progress) {
        Enrollment enrollment =
                enrollments.findById(id).orElseThrow(() -> notFound("Enrollment not found"));
        enrollment.setProgress(Math.max(0, Math.min(100, progress)));
        return enrollments.save(enrollment);
    }

    @Transactional(readOnly = true)
    List<Enrollment> studentEnrollments(Long id) {
        return enrollments.findByStudentId(id);
    }

    @Transactional(readOnly = true)
    long enrollmentCount(Long id) {
        return enrollments.countByCourseId(id);
    }

    @Transactional(readOnly = true)
    List<Map<String, Object>> learningLessons(Long studentId, Long courseId) {
        verifyEnrollment(studentId, courseId);
        return lessons.findByCourseIdOrderByLessonOrder(courseId).stream()
                .map(lesson -> lessonView(studentId, lesson))
                .toList();
    }

    @Transactional
    Map<String, Object> completeLesson(Long studentId, Long lessonId) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> notFound("Lesson not found"));
        verifyEnrollment(studentId, lesson.getCourseId());
        completions
                .findByStudentIdAndLessonId(studentId, lessonId)
                .orElseGet(() -> completions.save(new LessonCompletion(studentId, lessonId)));
        Enrollment enrollment =
                enrollments
                        .findByStudentIdAndCourseId(studentId, lesson.getCourseId())
                        .orElseThrow(() -> notFound("Enrollment not found"));
        List<Lesson> courseLessons = lessons.findByCourseIdOrderByLessonOrder(lesson.getCourseId());
        List<Long> lessonIds = courseLessons.stream().map(Lesson::getId).toList();
        long completed =
                lessonIds.isEmpty()
                        ? 0
                        : completions.countByStudentIdAndLessonIdIn(studentId, lessonIds);
        enrollment.setProgress(
                courseLessons.isEmpty()
                        ? 0
                        : (int) Math.round(completed * 100.0 / courseLessons.size()));
        enrollments.save(enrollment);
        record("LESSON", "A student completed " + lesson.getTitle());
        return Map.of(
                "lessonId",
                lessonId,
                "completed",
                true,
                "progress",
                enrollment.getProgress(),
                "status",
                enrollment.getStatus());
    }

    private void verifyEnrollment(Long studentId, Long courseId) {
        if (enrollments.findByStudentIdAndCourseId(studentId, courseId).isEmpty())
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You are not enrolled in this course");
    }

    private Map<String, Object> lessonView(Long studentId, Lesson lesson) {
        return Map.of(
                "id",
                lesson.getId(),
                "courseId",
                lesson.getCourseId(),
                "title",
                lesson.getTitle(),
                "description",
                lesson.getDescription(),
                "lessonOrder",
                lesson.getLessonOrder(),
                "completed",
                completions.findByStudentIdAndLessonId(studentId, lesson.getId()).isPresent());
    }

    @Transactional(readOnly = true)
    List<Assignment> courseAssignments(Long id) {
        return assignments.findByCourseId(id);
    }

    @Transactional
    Lesson createLesson(Long courseId, Map<String, Object> values, User actor) {
        Course course = course(courseId);
        requireCourseOwnership(course, actor);
        String title = text(values, "title", 150);
        String description = optionalText(values, "description", 4000);
        int order = integer(values, "lessonOrder", 1, 1000);
        if (lessons.findByCourseIdOrderByLessonOrder(courseId).stream()
                .anyMatch(lesson -> lesson.getLessonOrder() == order))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A lesson already uses this order");
        Lesson lesson = lessons.save(new Lesson(courseId, title, description, order));
        record("LESSON_CREATED", "A lesson was added to " + course.getTitle());
        return lesson;
    }

    @Transactional
    Lesson updateLesson(Long lessonId, Map<String, Object> values, User actor) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> notFound("Lesson not found"));
        Course course = course(lesson.getCourseId());
        requireCourseOwnership(course, actor);
        if (values.containsKey("title")) {
            lesson.setTitle(text(values, "title", 150));
        }
        if (values.containsKey("description")) {
            lesson.setDescription(optionalText(values, "description", 4000));
        }
        if (values.containsKey("lessonOrder")) {
            int order = integer(values, "lessonOrder", 1, 1000);
            if (lessons.findByCourseIdOrderByLessonOrder(course.getId()).stream()
                    .anyMatch(candidate -> candidate.getId().longValue() != lessonId
                            && candidate.getLessonOrder() == order))
                throw new ResponseStatusException(HttpStatus.CONFLICT, "A lesson already uses this order");
            lesson.setLessonOrder(order);
        }
        return lessons.save(lesson);
    }

    @Transactional
    void deleteLesson(Long lessonId, User actor) {
        Lesson lesson = lessons.findById(lessonId).orElseThrow(() -> notFound("Lesson not found"));
        requireCourseOwnership(course(lesson.getCourseId()), actor);
        completions.findAll().stream()
                .filter(completion -> completion.getLessonId().equals(lessonId))
                .forEach(completions::delete);
        lessons.delete(lesson);
    }

    @Transactional
    Assignment createAssignment(Map<String, Object> values, User actor) {
        Long courseId = number(values, "courseId");
        Course course = course(courseId);
        requireCourseOwnership(course, actor);
        String title = text(values, "title", 150);
        int points = integer(values, "points", 1, 1000);
        Assignment assignment =
                new Assignment(courseId, title, optionalText(values, "description", 4000), points);
        if (values.get("dueDate") != null) {
            try {
                assignment.setDueDate(java.time.LocalDateTime.parse(values.get("dueDate").toString()));
            } catch (java.time.format.DateTimeParseException ex) {
                throw bad("dueDate must be a valid ISO-8601 date-time");
            }
        }
        return assignments.save(assignment);
    }

    @Transactional
    Assignment updateAssignment(Long assignmentId, Map<String, Object> values, User actor) {
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> notFound("Assignment not found"));
        requireCourseOwnership(course(assignment.getCourseId()), actor);
        if (values.containsKey("title"))
            assignment.setTitle(text(values, "title", 150));
        if (values.containsKey("description"))
            assignment.setDescription(optionalText(values, "description", 4000));
        if (values.containsKey("points"))
            assignment.setPoints(integer(values, "points", 1, 1000));
        if (values.containsKey("dueDate")) {
            if (values.get("dueDate") == null) {
                assignment.setDueDate(null);
            } else {
            try {
                assignment.setDueDate(java.time.LocalDateTime.parse(values.get("dueDate").toString()));
            } catch (java.time.format.DateTimeParseException ex) {
                throw bad("dueDate must be a valid ISO-8601 date-time");
            }
            }
        }
        return assignments.save(assignment);
    }

    @Transactional
    void deleteAssignment(Long assignmentId, User actor) {
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> notFound("Assignment not found"));
        requireCourseOwnership(course(assignment.getCourseId()), actor);
        assignments.delete(assignment);
    }

    @Transactional
    Submission submit(User student, Map<String, Object> values) {
        Long assignmentId = number(values, "assignmentId");
        Assignment assignment = assignments.findById(assignmentId)
                .orElseThrow(() -> notFound("Assignment not found"));
        Course course = course(assignment.getCourseId());
        verifyEnrollment(student.getId(), course.getId());
        if (assignment.getDueDate() != null
                && java.time.LocalDateTime.now().isAfter(assignment.getDueDate()))
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The assignment deadline has passed");
        if (submissions.findByAssignmentIdAndStudentId(assignmentId, student.getId()).isPresent())
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You have already submitted this assignment");
        Submission result =
                submissions.save(
                        new Submission(
                                assignmentId,
                                student.getId(),
                                student.getName(),
                                text(values, "content", 10000)));
        record("SUBMISSION", student.getName() + " submitted an assignment");
        return result;
    }

    @Transactional(readOnly = true)
    List<Submission> assignmentSubmissions(Long id, User actor) {
        Assignment assignment = assignments.findById(id)
                .orElseThrow(() -> notFound("Assignment not found"));
        requireCourseOwnership(course(assignment.getCourseId()), actor);
        return submissions.findByAssignmentId(id);
    }

    @Transactional
    Submission grade(Long id, Map<String, Object> values, User actor) {
        Submission submission =
                submissions.findById(id).orElseThrow(() -> notFound("Submission not found"));
        Assignment assignment = assignments.findById(submission.getAssignmentId())
                .orElseThrow(() -> notFound("Assignment not found"));
        requireCourseOwnership(course(assignment.getCourseId()), actor);
        int grade = integer(values, "grade", 0, assignment.getPoints());
        submission.grade(grade, optionalText(values, "feedback", 4000));
        record("GRADE", "An assignment submission was graded");
        return submissions.save(submission);
    }

    @Transactional(readOnly = true)
    List<Submission> studentSubmissions(Long studentId) {
        return submissions.findByStudentId(studentId);
    }

    @Transactional
    Quiz createQuiz(Long courseId, Map<String, Object> values, User actor) {
        Course course = course(courseId);
        requireCourseOwnership(course, actor);
        Quiz quiz = quizzes.save(new Quiz(courseId, text(values, "title", 150),
                optionalText(values, "description", 4000)));
        record("QUIZ_CREATED", "A quiz was added to " + course.getTitle());
        return quiz;
    }

    @Transactional(readOnly = true)
    List<Quiz> courseQuizzes(Long courseId) {
        return quizzes.findByCourseId(courseId);
    }

    @Transactional
    QuizQuestion addQuizQuestion(Long quizId, Map<String, Object> values, User actor) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> notFound("Quiz not found"));
        requireCourseOwnership(course(quiz.getCourseId()), actor);
        Object rawOptions = values.get("options");
        if (!(rawOptions instanceof List<?> options) || options.size() < 2 || options.size() > 10)
            throw bad("A quiz question must have between 2 and 10 options");
        if (options.stream().anyMatch(option ->
                !(option instanceof String text) || text.isBlank() || text.length() > 300))
            throw bad("Quiz options must be non-empty text of at most 300 characters");
        int correctOption = integer(values, "correctOption", 0, options.size() - 1);
        try {
            String json = objectMapper.writeValueAsString(options);
            return quizQuestions.save(new QuizQuestion(quizId,
                    text(values, "prompt", 2000), json, correctOption));
        } catch (Exception ex) {
            throw bad("Invalid quiz options");
        }
    }

    @Transactional(readOnly = true)
    List<Map<String, Object>> quizQuestionsForStudent(Long quizId, User student) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> notFound("Quiz not found"));
        verifyEnrollment(student.getId(), quiz.getCourseId());
        List<Map<String, Object>> result = new ArrayList<>();
        for (QuizQuestion question : quizQuestions.findByQuizIdOrderByIdAsc(quizId)) {
            try {
                List<?> options = objectMapper.readValue(question.getOptionsJson(),
                        new TypeReference<List<?>>() {});
                result.add(Map.of("id", question.getId(), "prompt", question.getPrompt(),
                        "options", options));
            } catch (Exception ex) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Stored quiz question is invalid");
            }
        }
        return result;
    }

    @Transactional(readOnly = true)
    List<Map<String, Object>> quizQuestionsForInstructor(Long quizId, User instructor) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> notFound("Quiz not found"));
        requireCourseOwnership(course(quiz.getCourseId()), instructor);
        List<Map<String, Object>> result = new ArrayList<>();
        for (QuizQuestion question : quizQuestions.findByQuizIdOrderByIdAsc(quizId)) {
            try {
                List<?> options = objectMapper.readValue(question.getOptionsJson(), new TypeReference<List<?>>() {});
                result.add(Map.of("id", question.getId(), "quizId", quizId, "prompt", question.getPrompt(),
                        "options", options, "correctOption", question.getCorrectOption()));
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Stored quiz question is invalid");
            }
        }
        return result;
    }

    @Transactional
    void deleteQuizQuestion(Long quizId, Long questionId, User instructor) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> notFound("Quiz not found"));
        requireCourseOwnership(course(quiz.getCourseId()), instructor);
        if (!quizQuestions.existsById(questionId)
                || !quizQuestions.findById(questionId).orElseThrow().getQuizId().equals(quizId))
            throw notFound("Quiz question not found");
        quizQuestions.deleteById(questionId);
    }

    @Transactional
    QuizAttempt submitQuiz(Long quizId, Map<String, Object> values, User student) {
        Quiz quiz = quizzes.findById(quizId).orElseThrow(() -> notFound("Quiz not found"));
        verifyEnrollment(student.getId(), quiz.getCourseId());
        Object rawAnswers = values.get("answers");
        if (!(rawAnswers instanceof List<?> answers))
            throw bad("answers is required");
        List<QuizQuestion> questions = quizQuestions.findByQuizIdOrderByIdAsc(quizId);
        if (questions.isEmpty()) throw bad("This quiz has no questions");
        if (answers.size() != questions.size())
            throw bad("Submit exactly one answer for each quiz question");
        int score = 0;
        for (int i = 0; i < questions.size(); i++) {
            try {
                int answer = Integer.parseInt(answers.get(i).toString());
                List<?> options = objectMapper.readValue(questions.get(i).getOptionsJson(),
                        new TypeReference<List<?>>() {});
                if (answer < 0 || answer >= options.size()) throw bad("Quiz answer is out of range");
                if (answer == questions.get(i).getCorrectOption())
                    score++;
            } catch (NumberFormatException ex) {
                throw bad("Quiz answers must be numeric option indexes");
            } catch (com.fasterxml.jackson.core.JsonProcessingException ex) {
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                        "Stored quiz question is invalid");
            }
        }
        QuizAttempt attempt = quizAttempts.save(
                new QuizAttempt(quizId, student.getId(), score, questions.size()));
        record("QUIZ", student.getName() + " completed a quiz");
        return attempt;
    }

    @Transactional(readOnly = true)
    List<QuizAttempt> quizHistory(Long quizId, User student) {
        if (!quizzes.existsById(quizId)) throw notFound("Quiz not found");
        return quizAttempts.findByQuizIdAndStudentIdOrderByAttemptedAtDesc(quizId, student.getId());
    }

    Map<String, Object> analytics(Long instructorId) {
        return reporting.overview(instructorId);
    }

    List<Map<String, Object>> courseReport(Long instructorId) {
        return reporting.courseReport(instructorId);
    }

    List<Map<String, Object>> assignmentReport(Long courseId, User actor) {
        requireCourseOwnership(course(courseId), actor);
        return reporting.assignmentReport(courseId);
    }

    List<Map<String, Object>> studentProgress(Long studentId) {
        return reporting.studentProgress(studentId);
    }

    @Transactional(readOnly = true)
    PlatformSettings getSettings() {
        return settings.findById(1L).orElseGet(() -> settings.save(new PlatformSettings()));
    }

    @Transactional
    PlatformSettings updateSettings(Map<String, Object> values) {
        PlatformSettings value = getSettings();
        if (values.containsKey("platformName"))
            value.setPlatformName(text(values, "platformName", 100));
        if (values.containsKey("allowSelfEnrollment"))
            value.setAllowSelfEnrollment(Boolean.TRUE.equals(values.get("allowSelfEnrollment")));
        if (values.containsKey("maintenanceMode"))
            value.setMaintenanceMode(Boolean.TRUE.equals(values.get("maintenanceMode")));
        if (values.containsKey("timezone")) value.setTimezone(text(values, "timezone", 80));
        return settings.save(value);
    }

    @Transactional(readOnly = true)
    List<Map<String, Object>> activity() {
        return activities.findTop20ByOrderByCreatedAtDesc().stream()
                .map(
                        a ->
                                Map.<String, Object>of(
                                        "type",
                                        a.getType(),
                                        "message",
                                        a.getMessage(),
                                        "time",
                                        a.getCreatedAt().toString()))
                .toList();
    }

    @Transactional
    void record(String type, String message) {
        activities.save(new Activity(type, message));
    }

    private boolean matchesPassword(User user, String raw) {
        String stored = user.getPassword();
        return stored != null && stored.startsWith("$2") && passwordEncoder.matches(raw, stored);
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }

    private static ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    void requireCourseOwnershipForActor(Long courseId, User actor) {
        requireCourseOwnership(course(courseId), actor);
    }

    private static void requireCourseOwnership(Course course, User actor) {
        if (actor.getRole() != Role.ADMIN
                && !Objects.equals(course.getInstructorId(), actor.getId()))
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "You can only manage courses you own");
    }

    private static void requireText(String value, String name, int max) {
        if (value == null || value.isBlank() || value.length() > max)
            throw bad(name + " is required and must be at most " + max + " characters");
    }

    private static void requireEmail(String value) {
        if (value == null || !value.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))
            throw bad("A valid email is required");
    }

    private static void requirePassword(String value) {
        if (value == null || value.length() < 8)
            throw bad("Password must contain at least 8 characters");
    }

    private static String text(Map<String, Object> values, String key, int max) {
        String value = values.get(key) == null ? null : values.get(key).toString().trim();
        requireText(value, key, max);
        return value;
    }

    private static String optionalText(Map<String, Object> values, String key, int max) {
        if (values.get(key) == null) return "";
        String value = values.get(key).toString().trim();
        if (value.length() > max) throw bad(key + " is too long");
        return value;
    }

    private static Long number(Map<String, Object> values, String key) {
        try {
            if (values.get(key) == null) throw bad(key + " is required");
            return Long.valueOf(values.get(key).toString());
        } catch (NumberFormatException ex) {
            throw bad(key + " must be numeric");
        }
    }

    private static int integer(Map<String, Object> values, String key, int min, int max) {
        try {
            int value = Integer.parseInt(values.getOrDefault(key, 100).toString());
            if (value < min || value > max)
                throw bad(key + " must be between " + min + " and " + max);
            return value;
        } catch (NumberFormatException ex) {
            throw bad(key + " must be numeric");
        }
    }

    private static Role parseRole(Object value) {
        try {
            return Role.valueOf(value.toString().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw bad("Invalid role");
        }
    }
}
