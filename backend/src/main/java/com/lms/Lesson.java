package com.lms;

import jakarta.persistence.*;

/** One lesson of a course, ordered by {@code lessonOrder} (unique per course). */
@Entity
@Table(name = "course_lessons", uniqueConstraints = @UniqueConstraint(columnNames = {"courseId", "lessonOrder"}))
class Lesson {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    Long courseId;
    String title;

    @Column(length = 4000)
    String description;

    int lessonOrder;

    /** Required by JPA. */
    public Lesson() {}

    Lesson(Long courseId, String title, String description, int lessonOrder) {
        this.courseId = courseId;
        this.title = title;
        this.description = description;
        this.lessonOrder = lessonOrder;
    }

    public Long getId() { return id; }
    public Long getCourseId() { return courseId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public int getLessonOrder() { return lessonOrder; }
    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setLessonOrder(int lessonOrder) { this.lessonOrder = lessonOrder; }
}
