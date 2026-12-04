package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A student's answer to an assignment, optionally graded by the instructor. */
@Entity
class Submission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long assignmentId;
    Long studentId;
    String studentName;

    @Column(length = 10000)
    String content;

    /** {@code null} until graded. */
    Integer grade;

    @Column(length = 4000)
    String feedback;

    LocalDateTime submittedAt = LocalDateTime.now();

    /** Required by JPA. */
    public Submission() {}

    Submission(Long assignmentId, Long studentId, String studentName, String content) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.studentName = studentName;
        this.content = content;
    }

    public Long getId() { return id; }
    public Long getAssignmentId() { return assignmentId; }
    public Long getStudentId() { return studentId; }
    public String getStudentName() { return studentName; }
    public String getContent() { return content; }
    public Integer getGrade() { return grade; }
    public String getFeedback() { return feedback; }

    /** Records the instructor's grade and feedback. */
    public void grade(Integer grade, String feedback) {
        this.grade = grade;
        this.feedback = feedback;
    }
}
