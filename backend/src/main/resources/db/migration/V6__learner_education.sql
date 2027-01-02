CREATE TABLE learner_education_profiles (
    student_id BIGINT PRIMARY KEY,
    education_level VARCHAR(32) NOT NULL,
    grade INTEGER,
    course_name VARCHAR(120),
    study_year INTEGER,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_learner_education_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT chk_learner_education_fields CHECK (
        (education_level = 'SCHOOL' AND grade IS NOT NULL AND grade BETWEEN 1 AND 10 AND course_name IS NULL AND study_year IS NULL)
        OR (education_level = 'JUNIOR_COLLEGE' AND grade IS NOT NULL AND grade BETWEEN 11 AND 12 AND course_name IS NULL AND study_year IS NULL)
        OR (education_level IN ('UNDERGRADUATE','POSTGRADUATE','OTHER') AND grade IS NULL AND course_name IS NOT NULL
            AND (study_year IS NULL OR study_year BETWEEN 1 AND 8))
    )
);
