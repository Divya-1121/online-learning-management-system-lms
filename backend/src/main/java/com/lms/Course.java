package com.lms;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** A course offered by an instructor. Serialized directly as JSON by the API. */
@Entity
class Course {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;

    String title;

    @Column(length = 4000)
    String description;

    @Column(length = 4000)
    String syllabus;

    String category;
    String level;
    String thumbnail;
    boolean published = true;

    /** Owning instructor (users.id). Kept as a plain id; the name is denormalized for fast listing. */
    Long instructorId;
    String instructorName;

    LocalDateTime createdAt = LocalDateTime.now();

    /** Required by JPA. */
    public Course() {}

    Course(String title, String description, String syllabus, String category, String level,
           Long instructorId, String instructorName) {
        this.title = title;
        this.description = description;
        this.syllabus = syllabus;
        this.category = category;
        this.level = level;
        this.instructorId = instructorId;
        this.instructorName = instructorName;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getSyllabus() { return syllabus; }
    public String getCategory() { return category; }
    public String getLevel() { return level; }
    public String getThumbnail() { return thumbnail; }
    public boolean isPublished() { return published; }
    public Long getInstructorId() { return instructorId; }
    public String getInstructorName() { return instructorName; }

    public void setTitle(String title) { this.title = title; }
    public void setDescription(String description) { this.description = description; }
    public void setSyllabus(String syllabus) { this.syllabus = syllabus; }
    public void setCategory(String category) { this.category = category; }
    public void setLevel(String level) { this.level = level; }
    public void setPublished(boolean published) { this.published = published; }
}
