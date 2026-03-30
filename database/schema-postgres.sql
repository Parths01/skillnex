-- =====================================================================
-- SKILLNEX – PostgreSQL Database Schema
-- For Render.com deployment
-- =====================================================================

-- =====================================================================
-- TABLE 1: users  (IDs start at 1001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS users (
    id           BIGSERIAL      PRIMARY KEY,
    email        VARCHAR(255)   NOT NULL UNIQUE,
    full_name    VARCHAR(255),
    role         VARCHAR(50)    NOT NULL CHECK (role IN ('platform_admin', 'school_admin', 'teacher', 'student_school', 'student_self')),
    phone        VARCHAR(20),
    avatar_url   TEXT,
    password_hash VARCHAR(512),
    is_active    BOOLEAN        NOT NULL DEFAULT true,
    created_at   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE users_id_seq START WITH 1001;

-- =====================================================================
-- TABLE 2: schools  (IDs start at 2001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS schools (
    id         BIGSERIAL    PRIMARY KEY,
    name       VARCHAR(255) NOT NULL,
    address    TEXT,
    email      VARCHAR(255) UNIQUE,
    phone      VARCHAR(20),
    logo_url   TEXT,
    admin_id   BIGINT       REFERENCES users(id),
    is_active  BOOLEAN      NOT NULL DEFAULT true,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE schools_id_seq START WITH 2001;

-- =====================================================================
-- TABLE 3: classes  (IDs start at 3001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS classes (
    id            BIGSERIAL    PRIMARY KEY,
    school_id     BIGINT       NOT NULL REFERENCES schools(id),
    name          VARCHAR(100) NOT NULL,
    grade_level   VARCHAR(50),
    academic_year VARCHAR(20),
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE classes_id_seq START WITH 3001;

-- =====================================================================
-- TABLE 4: subjects  (IDs start at 4001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS subjects (
    id            BIGSERIAL    PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    description   TEXT,
    class_id      BIGINT       REFERENCES classes(id),
    teacher_id    BIGINT       REFERENCES users(id),
    thumbnail_url TEXT,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE subjects_id_seq START WITH 4001;

-- =====================================================================
-- TABLE 5: topics  (IDs start at 5001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS topics (
    id          BIGSERIAL    PRIMARY KEY,
    subject_id  BIGINT       NOT NULL REFERENCES subjects(id),
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    order_index INT          NOT NULL DEFAULT 0,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE topics_id_seq START WITH 5001;

-- =====================================================================
-- TABLE 6: enrollments  (IDs start at 6001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS enrollments (
    id          BIGSERIAL PRIMARY KEY,
    student_id  BIGINT    NOT NULL REFERENCES users(id),
    class_id    BIGINT    NOT NULL REFERENCES classes(id),
    school_id   BIGINT    NOT NULL REFERENCES schools(id),
    enrolled_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (student_id, class_id)
);

ALTER SEQUENCE enrollments_id_seq START WITH 6001;

-- =====================================================================
-- TABLE 7: ai_notes  (IDs start at 7001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS ai_notes (
    id           BIGSERIAL   PRIMARY KEY,
    topic_id     BIGINT      REFERENCES topics(id),
    generated_by BIGINT      REFERENCES users(id),
    content      TEXT        NOT NULL,
    grade_level  VARCHAR(50),
    note_type    VARCHAR(50) CHECK (note_type IN ('summary', 'explanation', 'key_points', 'examples')),
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE ai_notes_id_seq START WITH 7001;

-- =====================================================================
-- TABLE 8: quizzes  (IDs start at 8001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS quizzes (
    id               BIGSERIAL    PRIMARY KEY,
    topic_id         BIGINT       REFERENCES topics(id),
    title            VARCHAR(255) NOT NULL,
    duration_minutes INT,
    total_marks      INT,
    created_by       BIGINT       REFERENCES users(id),
    is_active        BOOLEAN      NOT NULL DEFAULT true,
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE quizzes_id_seq START WITH 8001;

-- =====================================================================
-- TABLE 9: questions  (IDs start at 9001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS questions (
    id             BIGSERIAL PRIMARY KEY,
    quiz_id        BIGINT    NOT NULL REFERENCES quizzes(id),
    question_text  TEXT      NOT NULL,
    option_a       TEXT      NOT NULL,
    option_b       TEXT      NOT NULL,
    option_c       TEXT,
    option_d       TEXT,
    correct_option CHAR(1)   NOT NULL CHECK (correct_option IN ('A', 'B', 'C', 'D')),
    marks          INT       NOT NULL DEFAULT 1,
    created_at     TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE questions_id_seq START WITH 9001;

-- =====================================================================
-- TABLE 10: exams  (IDs start at 10001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS exams (
    id               BIGSERIAL    PRIMARY KEY,
    subject_id       BIGINT       REFERENCES subjects(id),
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    duration_minutes INT,
    total_marks      INT,
    scheduled_at     TIMESTAMP,
    is_proctored     BOOLEAN      NOT NULL DEFAULT false,
    created_by       BIGINT       REFERENCES users(id),
    status           VARCHAR(50)  NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'scheduled', 'active', 'completed')),
    created_at       TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE exams_id_seq START WITH 10001;

-- =====================================================================
-- TABLE 11: exam_attempts  (IDs start at 11001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS exam_attempts (
    id                 BIGSERIAL    PRIMARY KEY,
    exam_id            BIGINT       NOT NULL REFERENCES exams(id),
    student_id         BIGINT       NOT NULL REFERENCES users(id),
    score              INT,
    started_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at       TIMESTAMP,
    status             VARCHAR(50)  NOT NULL DEFAULT 'in_progress' CHECK (status IN ('in_progress', 'completed', 'terminated')),
    termination_reason TEXT,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE exam_attempts_id_seq START WITH 11001;

-- =====================================================================
-- TABLE 12: proctoring_logs  (IDs start at 12001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS proctoring_logs (
    id               BIGSERIAL    PRIMARY KEY,
    exam_attempt_id  BIGINT       NOT NULL REFERENCES exam_attempts(id),
    student_id       BIGINT       NOT NULL REFERENCES users(id),
    violation_type   VARCHAR(100) NOT NULL,
    violation_message TEXT,
    warning_count    INT          NOT NULL DEFAULT 1,
    snapshot_url     TEXT,
    logged_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE proctoring_logs_id_seq START WITH 12001;

-- =====================================================================
-- TABLE 13: doubts  (IDs start at 13001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS doubts (
    id             BIGSERIAL    PRIMARY KEY,
    student_id     BIGINT       REFERENCES users(id),
    subject_id     BIGINT       REFERENCES subjects(id),
    question       TEXT         NOT NULL,
    image_url      TEXT,
    ai_answer      TEXT,
    teacher_answer TEXT,
    status         VARCHAR(50)  NOT NULL DEFAULT 'open' CHECK (status IN ('open', 'answered')),
    created_at     TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE doubts_id_seq START WITH 13001;

-- =====================================================================
-- TABLE 14: notifications  (IDs start at 14001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS notifications (
    id         BIGSERIAL    PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users(id),
    title      VARCHAR(255) NOT NULL,
    message    TEXT         NOT NULL,
    type       VARCHAR(50)  CHECK (type IN ('exam', 'assignment', 'result', 'reminder')),
    is_read    BOOLEAN      NOT NULL DEFAULT false,
    created_at TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP
);

ALTER SEQUENCE notifications_id_seq START WITH 14001;

-- =====================================================================
-- TABLE 15: progress_tracking  (IDs start at 15001)
-- =====================================================================
CREATE TABLE IF NOT EXISTS progress_tracking (
    id                    BIGSERIAL       PRIMARY KEY,
    student_id            BIGINT          NOT NULL REFERENCES users(id),
    subject_id            BIGINT          NOT NULL REFERENCES subjects(id),
    topics_completed      INT             NOT NULL DEFAULT 0,
    total_topics          INT             NOT NULL DEFAULT 0,
    completion_percentage DECIMAL(5, 2)   NOT NULL DEFAULT 0.00,
    last_studied_at       TIMESTAMP,
    updated_at            TIMESTAMP       NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE (student_id, subject_id)
);

ALTER SEQUENCE progress_tracking_id_seq START WITH 15001;

-- =====================================================================
-- CREATE INDEXES for performance
-- =====================================================================
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);
CREATE INDEX IF NOT EXISTS idx_schools_admin_id ON schools(admin_id);
CREATE INDEX IF NOT EXISTS idx_classes_school_id ON classes(school_id);
CREATE INDEX IF NOT EXISTS idx_subjects_class_id ON subjects(class_id);
CREATE INDEX IF NOT EXISTS idx_subjects_teacher_id ON subjects(teacher_id);
CREATE INDEX IF NOT EXISTS idx_topics_subject_id ON topics(subject_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_student_id ON enrollments(student_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_class_id ON enrollments(class_id);
CREATE INDEX IF NOT EXISTS idx_ai_notes_topic_id ON ai_notes(topic_id);
CREATE INDEX IF NOT EXISTS idx_quizzes_topic_id ON quizzes(topic_id);
CREATE INDEX IF NOT EXISTS idx_questions_quiz_id ON questions(quiz_id);
CREATE INDEX IF NOT EXISTS idx_exams_subject_id ON exams(subject_id);
CREATE INDEX IF NOT EXISTS idx_exam_attempts_exam_id ON exam_attempts(exam_id);
CREATE INDEX IF NOT EXISTS idx_exam_attempts_student_id ON exam_attempts(student_id);
CREATE INDEX IF NOT EXISTS idx_proctoring_logs_exam_attempt_id ON proctoring_logs(exam_attempt_id);
CREATE INDEX IF NOT EXISTS idx_doubts_student_id ON doubts(student_id);
CREATE INDEX IF NOT EXISTS idx_doubts_subject_id ON doubts(subject_id);
CREATE INDEX IF NOT EXISTS idx_notifications_user_id ON notifications(user_id);
CREATE INDEX IF NOT EXISTS idx_progress_tracking_student_id ON progress_tracking(student_id);

-- =====================================================================
-- SAMPLE DATA (optional, for testing)
-- =====================================================================

-- Insert admin user (id will be 1001)
INSERT INTO users (email, full_name, role, is_active)
VALUES ('admin@skillnex.com', 'Platform Admin', 'platform_admin', true)
ON CONFLICT (email) DO NOTHING;

-- Insert a test school (id will be 2001)
INSERT INTO schools (name, email, address, admin_id)
VALUES ('Demo School', 'demo@school.com', '123 Education Lane', 1001)
ON CONFLICT (email) DO NOTHING;

-- Insert a test class (id will be 3001)
INSERT INTO classes (school_id, name, grade_level, academic_year)
VALUES (2001, 'Class 10', '10', '2025-26');

-- Insert a test subject (id will be 4001)
INSERT INTO subjects (name, description, class_id)
VALUES ('Mathematics', 'Core Mathematics for Class 10', 3001);

-- Insert a test topic (id will be 5001)
INSERT INTO topics (subject_id, title, description, order_index)
VALUES (4001, 'Quadratic Equations', 'Understanding and solving quadratic equations', 1);
