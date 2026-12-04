CREATE UNIQUE INDEX uk_submission_assignment_student
    ON submission (assignment_id, student_id);

CREATE INDEX idx_course_published
    ON course (published);

CREATE INDEX idx_assignment_course_due
    ON assignment (course_id, due_date);

CREATE INDEX idx_submission_student
    ON submission (student_id);

CREATE INDEX idx_lesson_completion_student
    ON lesson_completions (student_id);
