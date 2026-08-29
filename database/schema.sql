-- =====================================================================
-- SKILLNEX – Complete Unified Database Schema (All 15 Tables)
-- Compatible with MySQL 8.x / MariaDB / H2 (MySQL Mode)
-- =====================================================================

-- CREATE DATABASE IF NOT EXISTS skillnex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
-- USE skillnex;

-- ---------------------------------------------------------------------
-- TABLE 1: users (User Accounts & Roles)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id            BIGINT          NOT NULL AUTO_INCREMENT,
    email         VARCHAR(255)    NOT NULL UNIQUE,
    full_name     VARCHAR(255),
    role          VARCHAR(50)     NOT NULL COMMENT 'platform_admin | school_admin | teacher | student_school | student_self',
    phone         VARCHAR(20),
    avatar_url    TEXT,
    password_hash VARCHAR(512),
    is_active     TINYINT(1)      NOT NULL DEFAULT 1,
    created_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_users_email (email),
    INDEX idx_users_role (role)
) ENGINE=InnoDB AUTO_INCREMENT=1001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 2: schools (Registered Educational Institutions)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS schools (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    name       VARCHAR(255)  NOT NULL,
    address    TEXT,
    email      VARCHAR(255)  UNIQUE,
    phone      VARCHAR(20),
    logo_url   TEXT,
    admin_id   BIGINT,
    is_active  TINYINT(1)    NOT NULL DEFAULT 1,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_schools_admin FOREIGN KEY (admin_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_schools_admin_id (admin_id)
) ENGINE=InnoDB AUTO_INCREMENT=2001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 3: classes (Grades & Class Cohorts)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS classes (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    school_id     BIGINT       NOT NULL,
    name          VARCHAR(100) NOT NULL COMMENT 'e.g. Class 10-A, MCA Sem 1',
    grade_level   VARCHAR(50),
    academic_year VARCHAR(20),
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_classes_school FOREIGN KEY (school_id) REFERENCES schools(id) ON DELETE CASCADE,
    INDEX idx_classes_school_id (school_id)
) ENGINE=InnoDB AUTO_INCREMENT=3001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 4: subjects (Course Subjects)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS subjects (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(255) NOT NULL,
    description   TEXT,
    class_id      BIGINT,
    teacher_id    BIGINT,
    thumbnail_url TEXT,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_subjects_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE SET NULL,
    CONSTRAINT fk_subjects_teacher FOREIGN KEY (teacher_id) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_subjects_class_id (class_id),
    INDEX idx_subjects_teacher_id (teacher_id)
) ENGINE=InnoDB AUTO_INCREMENT=4001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 5: topics (Chapter Topics within Subjects)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS topics (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    subject_id  BIGINT       NOT NULL,
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    order_index INT          NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_topics_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
    INDEX idx_topics_subject_id (subject_id)
) ENGINE=InnoDB AUTO_INCREMENT=5001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 6: enrollments (Student to Class Mapping)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS enrollments (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    student_id  BIGINT   NOT NULL,
    class_id    BIGINT   NOT NULL,
    school_id   BIGINT   NOT NULL,
    enrolled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_enrollment (student_id, class_id),
    CONSTRAINT fk_enrollments_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_enrollments_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
    CONSTRAINT fk_enrollments_school FOREIGN KEY (school_id) REFERENCES schools(id) ON DELETE CASCADE,
    INDEX idx_enrollments_student_id (student_id),
    INDEX idx_enrollments_class_id (class_id),
    INDEX idx_enrollments_school_id (school_id)
) ENGINE=InnoDB AUTO_INCREMENT=6001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 7: ai_notes (AI Generated Study Notes)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS ai_notes (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    topic_id     BIGINT,
    generated_by BIGINT,
    content      LONGTEXT    NOT NULL,
    grade_level  VARCHAR(50),
    note_type    VARCHAR(50) COMMENT 'summary | explanation | key_points | examples',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_ai_notes_topic FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE SET NULL,
    CONSTRAINT fk_ai_notes_user FOREIGN KEY (generated_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_ai_notes_topic_id (topic_id)
) ENGINE=InnoDB AUTO_INCREMENT=7001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 8: quizzes (Topic Quizzes)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS quizzes (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    topic_id         BIGINT,
    title            VARCHAR(255) NOT NULL,
    duration_minutes INT,
    total_marks      INT,
    created_by       BIGINT,
    is_active        TINYINT(1)   NOT NULL DEFAULT 1,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_quizzes_topic FOREIGN KEY (topic_id) REFERENCES topics(id) ON DELETE SET NULL,
    CONSTRAINT fk_quizzes_user FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_quizzes_topic_id (topic_id)
) ENGINE=InnoDB AUTO_INCREMENT=8001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 9: questions (Quiz Multiple Choice Questions)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS questions (
    id             BIGINT   NOT NULL AUTO_INCREMENT,
    quiz_id        BIGINT   NOT NULL,
    question_text  TEXT     NOT NULL,
    option_a       TEXT     NOT NULL,
    option_b       TEXT     NOT NULL,
    option_c       TEXT,
    option_d       TEXT,
    correct_option CHAR(1)  NOT NULL COMMENT 'A | B | C | D',
    marks          INT      NOT NULL DEFAULT 1,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_questions_quiz FOREIGN KEY (quiz_id) REFERENCES quizzes(id) ON DELETE CASCADE,
    INDEX idx_questions_quiz_id (quiz_id)
) ENGINE=InnoDB AUTO_INCREMENT=9001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 10: exams (Formal Scheduled / Proctored Exams)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exams (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    subject_id       BIGINT,
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    duration_minutes INT,
    total_marks      INT,
    scheduled_at     DATETIME,
    is_proctored     TINYINT(1)   NOT NULL DEFAULT 0,
    created_by       BIGINT,
    status           VARCHAR(50)  NOT NULL DEFAULT 'draft' COMMENT 'draft | scheduled | active | completed',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_exams_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE SET NULL,
    CONSTRAINT fk_exams_user FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    INDEX idx_exams_subject_id (subject_id)
) ENGINE=InnoDB AUTO_INCREMENT=10001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 11: exam_attempts (Student Exam Attempts)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS exam_attempts (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    exam_id            BIGINT      NOT NULL,
    student_id         BIGINT      NOT NULL,
    score              INT,
    started_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at       DATETIME,
    status             VARCHAR(50) NOT NULL DEFAULT 'in_progress' COMMENT 'in_progress | completed | terminated',
    termination_reason TEXT,
    created_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_exam_attempts_exam FOREIGN KEY (exam_id) REFERENCES exams(id) ON DELETE CASCADE,
    CONSTRAINT fk_exam_attempts_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_exam_attempts_exam_id (exam_id),
    INDEX idx_exam_attempts_student_id (student_id)
) ENGINE=InnoDB AUTO_INCREMENT=11001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 12: proctoring_logs (Anti-Cheating Log Events)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS proctoring_logs (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    exam_attempt_id   BIGINT       NOT NULL,
    student_id        BIGINT       NOT NULL,
    violation_type    VARCHAR(100) NOT NULL COMMENT 'face_not_found | multiple_faces | tab_switch | fullscreen_exit',
    violation_message TEXT,
    warning_count     INT          NOT NULL DEFAULT 1,
    snapshot_url      LONGTEXT,
    logged_at         DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_proctoring_logs_attempt FOREIGN KEY (exam_attempt_id) REFERENCES exam_attempts(id) ON DELETE CASCADE,
    CONSTRAINT fk_proctoring_logs_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_proctoring_logs_attempt_id (exam_attempt_id),
    INDEX idx_proctoring_logs_student_id (student_id)
) ENGINE=InnoDB AUTO_INCREMENT=12001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 13: doubts (Student Questions & Doubts)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS doubts (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    student_id     BIGINT,
    subject_id     BIGINT,
    question       LONGTEXT    NOT NULL,
    image_url      TEXT,
    ai_answer      LONGTEXT,
    teacher_answer LONGTEXT,
    status         VARCHAR(50) NOT NULL DEFAULT 'open' COMMENT 'open | answered',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_doubts_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_doubts_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE SET NULL,
    INDEX idx_doubts_student_id (student_id),
    INDEX idx_doubts_subject_id (subject_id)
) ENGINE=InnoDB AUTO_INCREMENT=13001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 14: notifications (User System Notifications)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL,
    title      VARCHAR(255) NOT NULL,
    message    TEXT         NOT NULL,
    type       VARCHAR(50)  COMMENT 'exam | assignment | result | reminder',
    is_read    TINYINT(1)   NOT NULL DEFAULT 0,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE,
    INDEX idx_notifications_user_id (user_id)
) ENGINE=InnoDB AUTO_INCREMENT=14001 DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------
-- TABLE 15: progress_tracking (Student Course Completion Analytics)
-- ---------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS progress_tracking (
    id                    BIGINT        NOT NULL AUTO_INCREMENT,
    student_id            BIGINT        NOT NULL,
    subject_id            BIGINT        NOT NULL,
    topics_completed      INT           NOT NULL DEFAULT 0,
    total_topics          INT           NOT NULL DEFAULT 0,
    completion_percentage DECIMAL(5, 2) NOT NULL DEFAULT 0.00,
    last_studied_at       DATETIME,
    updated_at            DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_progress (student_id, subject_id),
    CONSTRAINT fk_progress_student FOREIGN KEY (student_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_progress_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
    INDEX idx_progress_student_id (student_id),
    INDEX idx_progress_subject_id (subject_id)
) ENGINE=InnoDB AUTO_INCREMENT=15001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- INITIAL SEED DATA (For Testing & Quick Bootstrap)
-- =====================================================================

-- Platform Admin
INSERT INTO users (email, full_name, role, is_active)
VALUES ('admin@skillnex.com', 'Platform Admin', 'platform_admin', 1)
ON DUPLICATE KEY UPDATE email=email;

-- Demo School
INSERT INTO schools (name, email, address, admin_id)
VALUES ('Demo School', 'demo@school.com', '123 Education Lane', 1001)
ON DUPLICATE KEY UPDATE email=email;

-- Demo Class
INSERT INTO classes (school_id, name, grade_level, academic_year)
VALUES (2001, 'Class 10', '10', '2026-27');

-- Demo Subject
INSERT INTO subjects (name, description, class_id)
VALUES ('Mathematics', 'Core Mathematics for Class 10', 3001);

-- Demo Topic
INSERT INTO topics (subject_id, title, description, order_index)
VALUES (4001, 'Quadratic Equations', 'Understanding and solving quadratic equations', 1);
