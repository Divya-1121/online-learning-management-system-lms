package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Records that a student finished a lesson. Completing the same lesson twice is prevented by the unique key. */
@Entity
@Table(name = "lesson_completions", uniqueConstraints = @UniqueConstraint(columnNames = {"studentId", "lessonId"}))
class LessonCompletion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long studentId;
    Long lessonId;
    LocalDateTime completedAt = LocalDateTime.now();

    /** Required by JPA. */
    public LessonCompletion() {}

    LessonCompletion(Long studentId, Long lessonId) {
        this.studentId = studentId;
        this.lessonId = lessonId;
    }
    public Long getLessonId() { return lessonId; }
}
