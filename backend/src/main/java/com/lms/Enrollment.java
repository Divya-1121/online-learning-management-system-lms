package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A student's enrollment in a course. At most one row per (student, course). */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "courseId"}))
class Enrollment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long studentId;
    Long courseId;

    /** Denormalized so the student's course list needs no join. */
    String courseTitle;

    /** Percentage 0-100, derived from completed lessons. */
    int progress;

    /** {@code IN_PROGRESS} or {@code COMPLETED}; kept in sync by {@link #setProgress(int)}. */
    String status = "IN_PROGRESS";

    LocalDateTime enrolledAt = LocalDateTime.now();

    /** Required by JPA. */
    public Enrollment() {}

    Enrollment(Long studentId, Long courseId, String courseTitle) {
        this.studentId = studentId;
        this.courseId = courseId;
        this.courseTitle = courseTitle;
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public Long getCourseId() { return courseId; }
    public String getCourseTitle() { return courseTitle; }
    public int getProgress() { return progress; }
    public String getStatus() { return status; }
    public LocalDateTime getEnrolledAt() { return enrolledAt; }

    /** Updates progress and derives the status (100% means completed). */
    public void setProgress(int progress) {
        this.progress = progress;
        this.status = progress >= 100 ? "COMPLETED" : "IN_PROGRESS";
    }
}
