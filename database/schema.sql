-- =====================================================================
-- SKILLNEX – MySQL Database Schema
-- Run this in MySQL Workbench or terminal after creating the DB:
--   CREATE DATABASE skillnex CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
--   USE skillnex;
-- =====================================================================

-- =====================================================================
-- TABLE 1: users  (IDs start at 1001)
-- =====================================================================
CREATE TABLE users (
    id           BIGINT          NOT NULL AUTO_INCREMENT,
    email        VARCHAR(255)    NOT NULL UNIQUE,
    full_name    VARCHAR(255),
    role         VARCHAR(50)     NOT NULL  COMMENT 'platform_admin | school_admin | teacher | student_school | student_self',
    phone        VARCHAR(20),
    avatar_url   TEXT,
    password_hash VARCHAR(512),
    is_active    TINYINT(1)      NOT NULL DEFAULT 1,
    created_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=1001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 2: schools  (IDs start at 2001)
-- =====================================================================
CREATE TABLE schools (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    name       VARCHAR(255)  NOT NULL,
    address    TEXT,
    email      VARCHAR(255)  UNIQUE,
    phone      VARCHAR(20),
    logo_url   TEXT,
    admin_id   BIGINT        REFERENCES users(id),
    is_active  TINYINT(1)    NOT NULL DEFAULT 1,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=2001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 3: classes  (IDs start at 3001)
-- =====================================================================
CREATE TABLE classes (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    school_id     BIGINT       NOT NULL REFERENCES schools(id),
    name          VARCHAR(100) NOT NULL  COMMENT 'e.g. Class 10, MCA Sem 1',
    grade_level   VARCHAR(50),
    academic_year VARCHAR(20),
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=3001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 4: subjects  (IDs start at 4001)
-- =====================================================================
CREATE TABLE subjects (
    id            BIGINT       NOT NULL AUTO_INCREMENT,
    name          VARCHAR(255) NOT NULL,
    description   TEXT,
    class_id      BIGINT       REFERENCES classes(id),
    teacher_id    BIGINT       REFERENCES users(id),
    thumbnail_url TEXT,
    created_at    DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=4001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 5: topics  (IDs start at 5001)
-- =====================================================================
CREATE TABLE topics (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    subject_id  BIGINT       NOT NULL REFERENCES subjects(id),
    title       VARCHAR(255) NOT NULL,
    description TEXT,
    order_index INT          NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=5001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 6: enrollments  (IDs start at 6001)
-- =====================================================================
CREATE TABLE enrollments (
    id          BIGINT   NOT NULL AUTO_INCREMENT,
    student_id  BIGINT   NOT NULL REFERENCES users(id),
    class_id    BIGINT   NOT NULL REFERENCES classes(id),
    school_id   BIGINT   NOT NULL REFERENCES schools(id),
    enrolled_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_enrollment (student_id, class_id)
) ENGINE=InnoDB AUTO_INCREMENT=6001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 7: ai_notes  (IDs start at 7001)
-- =====================================================================
CREATE TABLE ai_notes (
    id           BIGINT      NOT NULL AUTO_INCREMENT,
    topic_id     BIGINT      REFERENCES topics(id),
    generated_by BIGINT      REFERENCES users(id),
    content      LONGTEXT    NOT NULL,
    grade_level  VARCHAR(50),
    note_type    VARCHAR(50) COMMENT 'summary | explanation | key_points | examples',
    created_at   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=7001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 8: quizzes  (IDs start at 8001)
-- =====================================================================
CREATE TABLE quizzes (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    topic_id         BIGINT       REFERENCES topics(id),
    title            VARCHAR(255) NOT NULL,
    duration_minutes INT,
    total_marks      INT,
    created_by       BIGINT       REFERENCES users(id),
    is_active        TINYINT(1)   NOT NULL DEFAULT 1,
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=8001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 9: questions  (IDs start at 9001)
-- =====================================================================
CREATE TABLE questions (
    id             BIGINT  NOT NULL AUTO_INCREMENT,
    quiz_id        BIGINT  NOT NULL REFERENCES quizzes(id),
    question_text  TEXT    NOT NULL,
    option_a       TEXT    NOT NULL,
    option_b       TEXT    NOT NULL,
    option_c       TEXT,
    option_d       TEXT,
    correct_option CHAR(1) NOT NULL COMMENT 'A | B | C | D',
    marks          INT     NOT NULL DEFAULT 1,
    created_at     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=9001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 10: exams  (IDs start at 10001)
-- =====================================================================
CREATE TABLE exams (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    subject_id       BIGINT       REFERENCES subjects(id),
    title            VARCHAR(255) NOT NULL,
    description      TEXT,
    duration_minutes INT,
    total_marks      INT,
    scheduled_at     DATETIME,
    is_proctored     TINYINT(1)   NOT NULL DEFAULT 0,
    created_by       BIGINT       REFERENCES users(id),
    status           VARCHAR(50)  NOT NULL DEFAULT 'draft' COMMENT 'draft | scheduled | active | completed',
    created_at       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=10001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 11: exam_attempts  (IDs start at 11001)
-- =====================================================================
CREATE TABLE exam_attempts (
    id                 BIGINT      NOT NULL AUTO_INCREMENT,
    exam_id            BIGINT      NOT NULL REFERENCES exams(id),
    student_id         BIGINT      NOT NULL REFERENCES users(id),
    score              INT,
    started_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    completed_at       DATETIME,
    status             VARCHAR(50) NOT NULL DEFAULT 'in_progress' COMMENT 'in_progress | completed | terminated',
    termination_reason TEXT,
    created_at         DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=11001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 12: proctoring_logs  (IDs start at 12001)
-- =====================================================================
CREATE TABLE proctoring_logs (
    id               BIGINT       NOT NULL AUTO_INCREMENT,
    exam_attempt_id  BIGINT       NOT NULL REFERENCES exam_attempts(id),
    student_id       BIGINT       NOT NULL REFERENCES users(id),
    violation_type   VARCHAR(100) NOT NULL COMMENT 'face_not_found | multiple_faces | tab_switch | fullscreen_exit',
    violation_message TEXT,
    warning_count    INT          NOT NULL DEFAULT 1,
    snapshot_url     LONGTEXT,
    logged_at        DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=12001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 13: doubts  (IDs start at 13001)
-- =====================================================================
CREATE TABLE doubts (
    id             BIGINT      NOT NULL AUTO_INCREMENT,
    student_id     BIGINT      REFERENCES users(id),
    subject_id     BIGINT      REFERENCES subjects(id),
    question       LONGTEXT    NOT NULL,
    image_url      TEXT,
    ai_answer      LONGTEXT,
    teacher_answer LONGTEXT,
    status         VARCHAR(50) NOT NULL DEFAULT 'open' COMMENT 'open | answered',
    created_at     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=13001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 14: notifications  (IDs start at 14001)
-- =====================================================================
CREATE TABLE notifications (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    user_id    BIGINT       NOT NULL REFERENCES users(id),
    title      VARCHAR(255) NOT NULL,
    message    TEXT         NOT NULL,
    type       VARCHAR(50)  COMMENT 'exam | assignment | result | reminder',
    is_read    TINYINT(1)   NOT NULL DEFAULT 0,
    created_at DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE=InnoDB AUTO_INCREMENT=14001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- TABLE 15: progress_tracking  (IDs start at 15001)
-- =====================================================================
CREATE TABLE progress_tracking (
    id                    BIGINT         NOT NULL AUTO_INCREMENT,
    student_id            BIGINT         NOT NULL REFERENCES users(id),
    subject_id            BIGINT         NOT NULL REFERENCES subjects(id),
    topics_completed      INT            NOT NULL DEFAULT 0,
    total_topics          INT            NOT NULL DEFAULT 0,
    completion_percentage DECIMAL(5, 2)  NOT NULL DEFAULT 0.00,
    last_studied_at       DATETIME,
    updated_at            DATETIME       NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uq_progress (student_id, subject_id)
) ENGINE=InnoDB AUTO_INCREMENT=15001 DEFAULT CHARSET=utf8mb4;

-- =====================================================================
-- SAMPLE DATA (optional, for testing)
-- =====================================================================

-- Insert admin user (id will be 1001)
INSERT INTO users (email, full_name, role, is_active)
VALUES ('admin@skillnex.com', 'Platform Admin', 'platform_admin', 1);

-- Insert a test school (id will be 2001)
INSERT INTO schools (name, email, address, admin_id)
VALUES ('Demo School', 'demo@school.com', '123 Education Lane', 1001);

-- Insert a test class (id will be 3001)
INSERT INTO classes (school_id, name, grade_level, academic_year)
VALUES (2001, 'Class 10', '10', '2025-26');

-- Insert a test subject (id will be 4001)
INSERT INTO subjects (name, description, class_id)
VALUES ('Mathematics', 'Core Mathematics for Class 10', 3001);

-- Insert a test topic (id will be 5001)
INSERT INTO topics (subject_id, title, description, order_index)
VALUES (4001, 'Quadratic Equations', 'Understanding and solving quadratic equations', 1);
