package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "quiz_attempt")
class QuizAttempt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long quizId;
    Long studentId;
    int score;
    int totalQuestions;
    LocalDateTime attemptedAt = LocalDateTime.now();

    public QuizAttempt() {}
    QuizAttempt(Long quizId, Long studentId, int score, int totalQuestions) {
        this.quizId = quizId;
        this.studentId = studentId;
        this.score = score;
        this.totalQuestions = totalQuestions;
    }

    public Long getId() { return id; }
    public Long getQuizId() { return quizId; }
    public Long getStudentId() { return studentId; }
    public int getScore() { return score; }
    public int getTotalQuestions() { return totalQuestions; }
    public LocalDateTime getAttemptedAt() { return attemptedAt; }
}
