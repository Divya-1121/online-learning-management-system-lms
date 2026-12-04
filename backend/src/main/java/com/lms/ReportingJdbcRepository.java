package com.lms;

import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Read-only reporting queries written as plain SQL with {@link NamedParameterJdbcTemplate}.
 * Aggregation happens in the database (GROUP BY / JOIN) instead of loading every row into memory.
 * All user-supplied values are bound as named parameters; only constant SQL fragments are
 * concatenated.
 */
@Repository
@Transactional(readOnly = true)
class ReportingJdbcRepository {
    private final NamedParameterJdbcTemplate jdbc;

    ReportingJdbcRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /**
     * Platform-wide overview, or scoped to one instructor's courses when {@code instructorId} is
     * given.
     */
    Map<String, Object> overview(Long instructorId) {
        boolean scoped = instructorId != null;
        MapSqlParameterSource params = new MapSqlParameterSource("instructorId", instructorId);

        String enrollmentSource =
                scoped
                        ? "enrollment e JOIN course c ON c.id = e.course_id WHERE c.instructor_id ="
                              + " :instructorId"
                        : "enrollment e WHERE 1 = 1";

        long users = count("SELECT COUNT(*) FROM users", params);
        long students =
                scoped
                        ? count(
                                "SELECT COUNT(DISTINCT e.student_id) FROM " + enrollmentSource,
                                params)
                        : count("SELECT COUNT(*) FROM users WHERE role = 'STUDENT'", params);
        long courses =
                scoped
                        ? count(
                                "SELECT COUNT(*) FROM course WHERE instructor_id = :instructorId",
                                params)
                        : count("SELECT COUNT(*) FROM course", params);
        long enrollments = count("SELECT COUNT(*) FROM " + enrollmentSource, params);
        long completed =
                count(
                        "SELECT COUNT(*) FROM " + enrollmentSource + " AND e.progress >= 100",
                        params);
        long submissions =
                scoped
                        ? count(
                                "SELECT COUNT(*) FROM submission s JOIN assignment a ON a.id ="
                                    + " s.assignment_id JOIN course c ON c.id = a.course_id WHERE"
                                    + " c.instructor_id = :instructorId",
                                params)
                        : count("SELECT COUNT(*) FROM submission", params);

        Map<String, Object> overview = new LinkedHashMap<>();
        overview.put("users", users);
        overview.put("students", students);
        overview.put("courses", courses);
        overview.put("enrollments", enrollments);
        overview.put("submissions", submissions);
        overview.put(
                "completionRate",
                enrollments == 0 ? 0L : Math.round(completed * 100.0 / enrollments));
        overview.put("monthlyEnrollments", monthlyEnrollments(enrollmentSource, params));
        return overview;
    }

    /** Enrollments per month for the last six months (zero-filled), grouped by the database. */
    private List<Map<String, Object>> monthlyEnrollments(
            String enrollmentSource, MapSqlParameterSource baseParams) {
        YearMonth current = YearMonth.now();
        YearMonth first = current.minusMonths(5);
        MapSqlParameterSource params =
                new MapSqlParameterSource(baseParams.getValues())
                        .addValue("from", Timestamp.valueOf(first.atDay(1).atStartOfDay()));

        Map<YearMonth, Long> counts = new LinkedHashMap<>();
        for (int offset = 5; offset >= 0; offset--) counts.put(current.minusMonths(offset), 0L);

        jdbc.query(
                "SELECT EXTRACT(YEAR FROM e.enrolled_at), EXTRACT(MONTH FROM e.enrolled_at),"
                    + " COUNT(*) FROM "
                        + enrollmentSource
                        + " AND e.enrolled_at >= :from GROUP BY EXTRACT(YEAR FROM e.enrolled_at),"
                        + " EXTRACT(MONTH FROM e.enrolled_at)",
                params,
                rs -> {
                    YearMonth month = YearMonth.of(rs.getInt(1), rs.getInt(2));
                    if (counts.containsKey(month)) counts.put(month, rs.getLong(3));
                });

        List<Map<String, Object>> view = new ArrayList<>();
        counts.forEach(
                (month, count) ->
                        view.add(
                                Map.of(
                                        "month",
                                        month.format(
                                                DateTimeFormatter.ofPattern("MMM", Locale.ENGLISH)),
                                        "count",
                                        count)));
        return view;
    }

    /** One row per course: enrolment, completion, average progress and assignment count. */
    List<Map<String, Object>> courseReport(Long instructorId) {
        boolean scoped = instructorId != null;
        String sql =
                "SELECT c.id, c.title, c.instructor_name, COUNT(e.id) AS enrolled,"
                    + " COALESCE(SUM(CASE WHEN e.status = 'COMPLETED' THEN 1 ELSE 0 END), 0) AS"
                    + " completed, COALESCE(AVG(e.progress), 0) AS avg_progress, (SELECT COUNT(*)"
                    + " FROM assignment a WHERE a.course_id = c.id) AS assignments FROM course c"
                    + " LEFT JOIN enrollment e ON e.course_id = c.id "
                        + (scoped ? "WHERE c.instructor_id = :instructorId " : "")
                        + "GROUP BY c.id, c.title, c.instructor_name ORDER BY c.title";
        RowMapper<Map<String, Object>> mapper =
                (rs, row) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("courseId", rs.getLong("id"));
                    item.put("title", rs.getString("title"));
                    item.put("instructorName", rs.getString("instructor_name"));
                    item.put("enrolled", rs.getLong("enrolled"));
                    item.put("completed", rs.getLong("completed"));
                    item.put(
                            "averageProgress",
                            Math.round(rs.getDouble("avg_progress") * 10.0) / 10.0);
                    item.put("assignments", rs.getLong("assignments"));
                    return item;
                };
        return jdbc.query(sql, new MapSqlParameterSource("instructorId", instructorId), mapper);
    }

    /** A student's progress per enrolled course, with lesson counts. */
    List<Map<String, Object>> studentProgress(Long studentId) {
        String sql =
                "SELECT e.course_id, e.course_title, e.progress, e.status, (SELECT COUNT(*) FROM"
                    + " course_lessons l WHERE l.course_id = e.course_id) AS total_lessons, (SELECT"
                    + " COUNT(*) FROM lesson_completions lc JOIN course_lessons l ON l.id ="
                    + " lc.lesson_id   WHERE lc.student_id = e.student_id AND l.course_id ="
                    + " e.course_id) AS completed_lessons FROM enrollment e WHERE e.student_id ="
                    + " :studentId ORDER BY e.enrolled_at DESC, e.id DESC";
        return jdbc.query(
                sql,
                new MapSqlParameterSource("studentId", studentId),
                (rs, row) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("courseId", rs.getLong("course_id"));
                    item.put("courseTitle", rs.getString("course_title"));
                    item.put("progress", rs.getInt("progress"));
                    item.put("status", rs.getString("status"));
                    item.put("totalLessons", rs.getLong("total_lessons"));
                    item.put("completedLessons", rs.getLong("completed_lessons"));
                    return item;
                });
    }

    /** Submission and grading statistics for each assignment of a course. */
    List<Map<String, Object>> assignmentReport(Long courseId) {
        String sql =
                "SELECT a.id, a.title, a.points, COUNT(s.id) AS submissions, COUNT(s.grade) AS"
                    + " graded, AVG(s.grade) AS avg_grade FROM assignment a LEFT JOIN submission s"
                    + " ON s.assignment_id = a.id WHERE a.course_id = :courseId GROUP BY a.id,"
                    + " a.title, a.points ORDER BY a.id";
        return jdbc.query(
                sql,
                new MapSqlParameterSource("courseId", courseId),
                (rs, row) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("assignmentId", rs.getLong("id"));
                    item.put("title", rs.getString("title"));
                    item.put("points", rs.getInt("points"));
                    item.put("submissions", rs.getLong("submissions"));
                    item.put("graded", rs.getLong("graded"));
                    double average = rs.getDouble("avg_grade");
                    item.put(
                            "averageGrade",
                            rs.wasNull() ? null : Math.round(average * 10.0) / 10.0);
                    return item;
                });
    }

    private long count(String sql, MapSqlParameterSource params) {
        Long value = jdbc.queryForObject(sql, params, Long.class);
        return value == null ? 0L : value;
    }
}
