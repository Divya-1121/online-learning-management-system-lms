package com.lms;

import jakarta.persistence.*;

@Entity
class Quiz {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    Long courseId;
    String title;

    @Column(length = 4000)
    String description;

    public Quiz() {}
    Quiz(Long courseId, String title, String description) {
        this.courseId = courseId;
        this.title = title;
        this.description = description;
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
