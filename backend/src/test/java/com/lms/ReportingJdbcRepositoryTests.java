package com.lms;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ReportingJdbcRepositoryTests extends IntegrationTestBase {
    @Autowired ReportingJdbcRepository reporting;
    @Autowired UserRepository users;
    @Autowired CourseRepository courses;
    @Autowired EnrollmentRepository enrollments;
    @Autowired AssignmentRepository assignments;
    @Autowired SubmissionRepository submissions;

    private User newUser(String prefix, Role role) {
        return users.save(new User(prefix, prefix + "-" + UUID.randomUUID() + "@test.local", "x", role));
    }

    private Course newCourse(User instructor, String title) {
        return courses.save(new Course(title, "d", "s", "c", "l", instructor.getId(), instructor.getName()));
    }

    @Test
    @SuppressWarnings("unchecked")
    void overviewIsAggregatedInSqlAndScopedToTheInstructor() {
        User instructor = newUser("inst", Role.INSTRUCTOR);
        User other = newUser("other", Role.INSTRUCTOR);
        Course course = newCourse(instructor, "Scoped course");
        newCourse(other, "Someone else's course");

        User finished = newUser("s1", Role.STUDENT);
        User halfway = newUser("s2", Role.STUDENT);
        Enrollment done = new Enrollment(finished.getId(), course.getId(), course.getTitle());
        done.setProgress(100);
        enrollments.save(done);
        enrollments.save(new Enrollment(halfway.getId(), course.getId(), course.getTitle()));

        Map<String, Object> overview = reporting.overview(instructor.getId());

        assertThat(overview.get("courses")).isEqualTo(1L);
        assertThat(overview.get("students")).isEqualTo(2L);
        assertThat(overview.get("enrollments")).isEqualTo(2L);
        assertThat(overview.get("completionRate")).isEqualTo(50L);

        List<Map<String, Object>> monthly = (List<Map<String, Object>>) overview.get("monthlyEnrollments");
        assertThat(monthly).hasSize(6);
        assertThat(monthly.get(5).get("count")).isEqualTo(2L);
        assertThat(monthly.subList(0, 5)).allSatisfy(month -> assertThat(month.get("count")).isEqualTo(0L));
    }

    @Test
    void platformWideOverviewCountsEverything() {
        newUser("count-me", Role.STUDENT);
        Map<String, Object> overview = reporting.overview(null);
        assertThat((Long) overview.get("users")).isGreaterThanOrEqualTo(1L);
        assertThat((Long) overview.get("students")).isGreaterThanOrEqualTo(1L);
    }

    @Test
    void courseReportShowsEnrolmentCompletionAndAverageProgress() {
        User instructor = newUser("inst", Role.INSTRUCTOR);
        Course course = newCourse(instructor, "Report course");
        assignments.save(new Assignment(course.getId(), "A1", "d", 100));

        Enrollment done = new Enrollment(newUser("a", Role.STUDENT).getId(), course.getId(), course.getTitle());
        done.setProgress(100);
        enrollments.save(done);
        Enrollment half = new Enrollment(newUser("b", Role.STUDENT).getId(), course.getId(), course.getTitle());
        half.setProgress(0);
        enrollments.save(half);

        List<Map<String, Object>> report = reporting.courseReport(instructor.getId());

        assertThat(report).hasSize(1);
        Map<String, Object> row = report.get(0);
        assertThat(row.get("courseId")).isEqualTo(course.getId());
        assertThat(row.get("enrolled")).isEqualTo(2L);
        assertThat(row.get("completed")).isEqualTo(1L);
        assertThat(row.get("averageProgress")).isEqualTo(50.0);
        assertThat(row.get("assignments")).isEqualTo(1L);
    }

    @Test
    void assignmentReportCountsSubmissionsAndAveragesGrades() {
        User instructor = newUser("inst", Role.INSTRUCTOR);
        Course course = newCourse(instructor, "Grading course");
        Assignment assignment = assignments.save(new Assignment(course.getId(), "Essay", "d", 100));
        User student = newUser("stu", Role.STUDENT);

        Submission graded = new Submission(assignment.getId(), student.getId(), student.getName(), "work");
        graded.grade(80, "good");
        submissions.save(graded);
        submissions.save(new Submission(assignment.getId(), newUser("stu2", Role.STUDENT).getId(), "stu2", "late work"));

        List<Map<String, Object>> report = reporting.assignmentReport(course.getId());

        assertThat(report).hasSize(1);
        assertThat(report.get(0).get("submissions")).isEqualTo(2L);
        assertThat(report.get(0).get("graded")).isEqualTo(1L);
        assertThat(report.get(0).get("averageGrade")).isEqualTo(80.0);
    }

    @Test
    void studentProgressListsEnrolledCoursesWithLessonCounts() {
        User instructor = newUser("inst", Role.INSTRUCTOR);
        Course course = newCourse(instructor, "Progress course");
        User student = newUser("stu", Role.STUDENT);
        enrollments.save(new Enrollment(student.getId(), course.getId(), course.getTitle()));

        List<Map<String, Object>> progress = reporting.studentProgress(student.getId());

        assertThat(progress).hasSize(1);
        assertThat(progress.get(0).get("courseTitle")).isEqualTo("Progress course");
        assertThat(progress.get(0).get("totalLessons")).isEqualTo(0L);
        assertThat(progress.get(0).get("completedLessons")).isEqualTo(0L);
    }
}
