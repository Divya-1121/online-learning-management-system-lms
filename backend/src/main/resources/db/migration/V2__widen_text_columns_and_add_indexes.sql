-- Databases created earlier by Hibernate ddl-auto=update have VARCHAR(255) for these columns,
-- although the API accepts longer values. Widen them (no-op for fresh databases).
ALTER TABLE course     ALTER COLUMN syllabus    SET DATA TYPE VARCHAR(4000);
ALTER TABLE assignment ALTER COLUMN description SET DATA TYPE VARCHAR(4000);
ALTER TABLE submission ALTER COLUMN content     SET DATA TYPE VARCHAR(10000);
ALTER TABLE submission ALTER COLUMN feedback    SET DATA TYPE VARCHAR(4000);

-- Indexes for the lookups and reporting joins used by the JDBC repository.
CREATE INDEX IF NOT EXISTS idx_course_instructor      ON course (instructor_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_course      ON enrollment (course_id);
CREATE INDEX IF NOT EXISTS idx_enrollment_enrolled_at ON enrollment (enrolled_at);
CREATE INDEX IF NOT EXISTS idx_assignment_course      ON assignment (course_id);
CREATE INDEX IF NOT EXISTS idx_submission_assignment  ON submission (assignment_id);
CREATE INDEX IF NOT EXISTS idx_activity_created_at    ON activity (created_at);
