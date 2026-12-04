package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Work set by an instructor for a course. */
@Entity
class Assignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long courseId;
    String title;

    @Column(length = 4000)
    String description;

    LocalDateTime dueDate;
    int points = 100;

    /** Required by JPA. */
    public Assignment() {}

    Assignment(Long courseId, String title, String description, int points) {
        this.courseId = courseId;
        this.title = title;
        this.description = description;
        this.points = points;
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDateTime getDueDate() { return dueDate; }
    public int getPoints() { return points; }

    public void setDueDate(LocalDateTime dueDate) { this.dueDate = dueDate; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setPoints(int points) { this.points = points; }
}
