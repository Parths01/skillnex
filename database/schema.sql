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
-- SEED DATA (Comprehensive 15-Table Dataset)
-- =====================================================================

-- =========================================================
-- 1. USERS (IDs: 1001+)
-- =========================================================
INSERT INTO users
(id, email, full_name, role, phone, password_hash, is_active)
VALUES
(1001, 'admin@skillnex.com', 'Skillnex Platform Admin', 'platform_admin', '9876543201', '$2b$10$demo_admin_hash', 1),
(1002, 'admin@sunrise.edu', 'Rajesh Sharma', 'school_admin', '9876543202', '$2b$10$demo_hash_1002', 1),
(1003, 'admin@greenwood.edu', 'Priya Mehta', 'school_admin', '9876543203', '$2b$10$demo_hash_1003', 1),
(1004, 'amit.teacher@skillnex.com', 'Amit Patil', 'teacher', '9876543204', '$2b$10$demo_hash_1004', 1),
(1005, 'neha.teacher@skillnex.com', 'Neha Joshi', 'teacher', '9876543205', '$2b$10$demo_hash_1005', 1),
(1006, 'rohit.teacher@skillnex.com', 'Rohit Kulkarni', 'teacher', '9876543206', '$2b$10$demo_hash_1006', 1),
(1007, 'sneha.teacher@skillnex.com', 'Sneha Deshmukh', 'teacher', '9876543207', '$2b$10$demo_hash_1007', 1),
(1008, 'student1@gmail.com', 'Aarav Shah', 'student_school', '9876543208', '$2b$10$demo_hash_1008', 1),
(1009, 'student2@gmail.com', 'Ishita Patil', 'student_school', '9876543209', '$2b$10$demo_hash_1009', 1),
(1010, 'student3@gmail.com', 'Vihaan Joshi', 'student_school', '9876543210', '$2b$10$demo_hash_1010', 1),
(1011, 'student4@gmail.com', 'Ananya Kulkarni', 'student_school', '9876543211', '$2b$10$demo_hash_1011', 1),
(1012, 'student5@gmail.com', 'Aditya Deshmukh', 'student_school', '9876543212', '$2b$10$demo_hash_1012', 1),
(1013, 'student6@gmail.com', 'Sara Khan', 'student_school', '9876543213', '$2b$10$demo_hash_1013', 1),
(1014, 'student7@gmail.com', 'Kabir Joshi', 'student_school', '9876543214', '$2b$10$demo_hash_1014', 1),
(1015, 'student8@gmail.com', 'Myra Sharma', 'student_school', '9876543215', '$2b$10$demo_hash_1015', 1),
(1016, 'student9@gmail.com', 'Arjun Patil', 'student_self', '9876543216', '$2b$10$demo_hash_1016', 1),
(1017, 'student10@gmail.com', 'Riya Mehta', 'student_self', '9876543217', '$2b$10$demo_hash_1017', 1)
ON DUPLICATE KEY UPDATE email=email;

-- =========================================================
-- 2. SCHOOLS (IDs: 2001+)
-- =========================================================
INSERT INTO schools
(id, name, address, email, phone, admin_id, is_active)
VALUES
(2001, 'Sunrise International School', 'Pimpri, Pune, Maharashtra', 'admin@sunrise.edu', '02040001001', 1002, 1),
(2002, 'Greenwood Public School', 'Wakad, Pune, Maharashtra', 'admin@greenwood.edu', '02040001002', 1003, 1)
ON DUPLICATE KEY UPDATE email=email;

-- =========================================================
-- 3. CLASSES (IDs: 3001+)
-- =========================================================
INSERT INTO classes
(id, school_id, name, grade_level, academic_year)
VALUES
(3001, 2001, 'Class 10 - A', '10', '2026-27'),
(3002, 2001, 'Class 10 - B', '10', '2026-27'),
(3003, 2001, 'Class 9 - A', '9', '2026-27'),
(3004, 2002, 'Class 10 - A', '10', '2026-27'),
(3005, 2002, 'Class 9 - A', '9', '2026-27')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 4. SUBJECTS (IDs: 4001+)
-- =========================================================
INSERT INTO subjects
(id, name, description, class_id, teacher_id)
VALUES
(4001, 'Mathematics', 'Core Mathematics for Class 10', 3001, 1004),
(4002, 'Science', 'Physics, Chemistry and Biology fundamentals', 3001, 1005),
(4003, 'English', 'English Grammar and Literature', 3001, 1007),
(4004, 'Computer Science', 'Programming and Computer Fundamentals', 3001, 1006),
(4005, 'Mathematics', 'Mathematics for Class 10', 3004, 1004),
(4006, 'Science', 'Science for Class 10', 3004, 1005)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 5. TOPICS (IDs: 5001+)
-- =========================================================
INSERT INTO topics
(id, subject_id, title, description, order_index)
VALUES
(5001, 4001, 'Real Numbers', 'Euclid division algorithm and fundamental theorem of arithmetic', 1),
(5002, 4001, 'Polynomials', 'Zeros of polynomials and relationship between zeros and coefficients', 2),
(5003, 4001, 'Quadratic Equations', 'Understanding and solving quadratic equations', 3),
(5004, 4001, 'Arithmetic Progressions', 'Sequences and arithmetic progression concepts', 4),
(5005, 4002, 'Chemical Reactions', 'Types of chemical reactions and equations', 1),
(5006, 4002, 'Acids Bases and Salts', 'Properties and applications of acids, bases and salts', 2),
(5007, 4002, 'Light Reflection', 'Reflection of light and mirror concepts', 3),
(5008, 4003, 'Grammar', 'Fundamental English grammar concepts', 1),
(5009, 4003, 'Literature', 'Reading and understanding literary texts', 2),
(5010, 4004, 'Programming Basics', 'Variables, data types, conditions and loops', 1),
(5011, 4004, 'Database Basics', 'Introduction to relational databases and SQL', 2),
(5012, 4004, 'Computer Networks', 'Basic networking concepts', 3)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 6. ENROLLMENTS (IDs: 6001+)
-- =========================================================
INSERT INTO enrollments
(id, student_id, class_id, school_id)
VALUES
(6001, 1008, 3001, 2001),
(6002, 1009, 3001, 2001),
(6003, 1010, 3001, 2001),
(6004, 1011, 3001, 2001),
(6005, 1012, 3002, 2001),
(6006, 1013, 3002, 2001),
(6007, 1014, 3004, 2002),
(6008, 1015, 3004, 2002)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 7. AI NOTES (IDs: 7001+)
-- =========================================================
INSERT INTO ai_notes
(id, topic_id, generated_by, content, grade_level, note_type)
VALUES
(7001, 5001, 1001, 'Real numbers include rational and irrational numbers. Euclids division lemma is useful for finding HCF.', '10', 'summary'),
(7002, 5003, 1001, 'A quadratic equation is generally represented as ax² + bx + c = 0 where a is not equal to zero.', '10', 'explanation'),
(7003, 5003, 1001, 'Key methods include factorisation, completing the square and the quadratic formula.', '10', 'key_points'),
(7004, 5005, 1001, 'Chemical reactions can be classified as combination, decomposition, displacement and double displacement reactions.', '10', 'summary'),
(7005, 5010, 1001, 'Programming fundamentals include variables, data types, operators, conditions and loops.', '10', 'summary'),
(7006, 5011, 1001, 'SQL allows users to create, read, update and delete data stored in relational databases.', '10', 'explanation')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 8. QUIZZES (IDs: 8001+)
-- =========================================================
INSERT INTO quizzes
(id, topic_id, title, duration_minutes, total_marks, created_by, is_active)
VALUES
(8001, 5003, 'Quadratic Equations Quiz', 15, 5, 1004, 1),
(8002, 5001, 'Real Numbers Quiz', 10, 5, 1004, 1),
(8003, 5005, 'Chemical Reactions Quiz', 15, 5, 1005, 1),
(8004, 5010, 'Programming Basics Quiz', 15, 5, 1006, 1)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 9. QUESTIONS (IDs: 9001+)
-- =========================================================
INSERT INTO questions
(id, quiz_id, question_text, option_a, option_b, option_c, option_d, correct_option, marks)
VALUES
(9001, 8001, 'What is the general form of a quadratic equation?', 'ax + b = 0', 'ax² + bx + c = 0', 'ax³ + bx² + c = 0', 'a/x + b = 0', 'B', 1),
(9002, 8001, 'What is the degree of a quadratic equation?', '1', '2', '3', '4', 'B', 1),
(9003, 8001, 'Which formula is used to find roots of a quadratic equation?', 'x = b/a', 'x = -b/a', 'x = (-b ± √(b²-4ac))/2a', 'x = a/b', 'C', 1),
(9004, 8001, 'If the discriminant is zero, the equation has:', 'No roots', 'Two distinct roots', 'Two equal roots', 'Three roots', 'C', 1),
(9005, 8001, 'The discriminant of ax² + bx + c = 0 is:', 'a² - 4bc', 'b² - 4ac', 'c² - 4ab', 'a² + b²', 'B', 1),
(9006, 8002, 'Which of the following is an irrational number?', '1/2', '3', '√2', '0.25', 'C', 1),
(9007, 8002, 'Euclids division algorithm is mainly used to find:', 'LCM', 'HCF', 'Average', 'Percentage', 'B', 1),
(9008, 8002, 'Which number is a prime number?', '9', '15', '17', '21', 'C', 1),
(9009, 8002, 'A rational number can be expressed as:', 'p/q where q ≠ 0', 'p/0', 'Only a decimal', 'Only an integer', 'A', 1),
(9010, 8002, 'Which number is neither positive nor negative?', '-1', '1', '0', '2', 'C', 1),
(9011, 8003, 'A reaction in which two substances combine to form one product is called:', 'Decomposition', 'Combination', 'Displacement', 'Neutralisation', 'B', 1),
(9012, 8003, 'Breaking a compound into simpler substances is:', 'Combination', 'Decomposition', 'Displacement', 'Oxidation', 'B', 1),
(9013, 8003, 'Rusting of iron is an example of:', 'Oxidation', 'Reduction', 'Neutralisation', 'Precipitation', 'A', 1),
(9014, 8003, 'Acids generally have a pH:', 'Greater than 7', 'Equal to 7', 'Less than 7', 'Exactly 14', 'C', 1),
(9015, 8003, 'A reaction between an acid and a base produces:', 'Only acid', 'Only base', 'Salt and water', 'Oxygen', 'C', 1),
(9016, 8004, 'Which keyword is commonly used to declare a variable in JavaScript?', 'var', 'define', 'variable', 'declare', 'A', 1),
(9017, 8004, 'Which data type represents true or false?', 'String', 'Boolean', 'Integer', 'Array', 'B', 1),
(9018, 8004, 'Which loop repeats while a condition is true?', 'if', 'while', 'switch', 'case', 'B', 1),
(9019, 8004, 'Which symbol is commonly used for strict equality in JavaScript?', '=', '==', '===', '!=', 'C', 1),
(9020, 8004, 'Which of these is used to store multiple values?', 'Array', 'Boolean', 'Number', 'Operator', 'A', 1)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 10. EXAMS (IDs: 10001+)
-- =========================================================
INSERT INTO exams
(id, subject_id, title, description, duration_minutes, total_marks, scheduled_at, is_proctored, created_by, status)
VALUES
(10001, 4001, 'Mathematics Mid Term Examination', 'Mid-term examination covering major mathematics topics.', 60, 50, '2026-09-10 10:00:00', 1, 1004, 'scheduled'),
(10002, 4002, 'Science Unit Test', 'Assessment covering chemical reactions and light.', 45, 40, '2026-09-12 10:00:00', 1, 1005, 'scheduled'),
(10003, 4004, 'Computer Science Test', 'Programming and database fundamentals assessment.', 45, 40, '2026-09-15 11:00:00', 0, 1006, 'draft')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 11. EXAM ATTEMPTS (IDs: 11001+)
-- =========================================================
INSERT INTO exam_attempts
(id, exam_id, student_id, score, started_at, completed_at, status, termination_reason)
VALUES
(11001, 10001, 1008, 44, '2026-09-10 10:02:00', '2026-09-10 10:52:00', 'completed', NULL),
(11002, 10001, 1009, 39, '2026-09-10 10:01:00', '2026-09-10 10:55:00', 'completed', NULL),
(11003, 10001, 1010, 47, '2026-09-10 10:00:00', '2026-09-10 10:48:00', 'completed', NULL),
(11004, 10002, 1008, 35, '2026-09-12 10:03:00', '2026-09-12 10:42:00', 'completed', NULL),
(11005, 10002, 1009, NULL, '2026-09-12 10:05:00', NULL, 'terminated', 'Multiple faces detected')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 12. PROCTORING LOGS (IDs: 12001+)
-- =========================================================
INSERT INTO proctoring_logs
(id, exam_attempt_id, student_id, violation_type, violation_message, warning_count, snapshot_url)
VALUES
(12001, 11001, 1008, 'tab_switch', 'Student switched browser tab during examination.', 1, 'https://example.com/snapshots/12001.jpg'),
(12002, 11002, 1009, 'fullscreen_exit', 'Student exited fullscreen mode.', 1, 'https://example.com/snapshots/12002.jpg'),
(12003, 11005, 1009, 'multiple_faces', 'Multiple faces detected in camera frame.', 3, 'https://example.com/snapshots/12003.jpg'),
(12004, 11005, 1009, 'face_not_found', 'Student face was not detected.', 2, 'https://example.com/snapshots/12004.jpg')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 13. DOUBTS (IDs: 13001+)
-- =========================================================
INSERT INTO doubts
(id, student_id, subject_id, question, image_url, ai_answer, teacher_answer, status)
VALUES
(13001, 1008, 4001, 'How do I solve a quadratic equation using the quadratic formula?', NULL, 'Use x = (-b ± √(b² - 4ac)) / 2a after identifying a, b and c.', 'Correct. First calculate the discriminant and then apply the formula.', 'answered'),
(13002, 1009, 4002, 'What is the difference between combination and decomposition reactions?', NULL, 'Combination produces one product from multiple reactants, while decomposition breaks one compound into simpler substances.', NULL, 'open'),
(13003, 1010, 4004, 'What is the difference between == and === in JavaScript?', NULL, '== compares values after type conversion, while === compares both value and type.', 'Good question. Always prefer === when you want strict comparison.', 'answered'),
(13004, 1011, 4001, 'Can you explain Euclids division algorithm with an example?', NULL, 'For positive integers a and b, a = bq + r where 0 ≤ r < b.', NULL, 'open')
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 14. NOTIFICATIONS (IDs: 14001+)
-- =========================================================
INSERT INTO notifications
(id, user_id, title, message, type, is_read)
VALUES
(14001, 1008, 'Exam Scheduled', 'Your Mathematics Mid Term Examination is scheduled for September 10, 2026.', 'exam', 0),
(14002, 1009, 'Exam Scheduled', 'Your Mathematics Mid Term Examination is scheduled for September 10, 2026.', 'exam', 1),
(14003, 1010, 'Quiz Available', 'A new Quadratic Equations Quiz is available.', 'reminder', 0),
(14004, 1008, 'Exam Result', 'Your Mathematics Mid Term score is 44/50.', 'result', 1),
(14005, 1011, 'Doubt Answered', 'Your teacher has answered your doubt.', 'reminder', 0),
(14006, 1012, 'Study Reminder', 'Continue your Science topic to improve your progress.', 'reminder', 0)
ON DUPLICATE KEY UPDATE id=id;

-- =========================================================
-- 15. PROGRESS TRACKING (IDs: 15001+)
-- =========================================================
INSERT INTO progress_tracking
(id, student_id, subject_id, topics_completed, total_topics, completion_percentage, last_studied_at)
VALUES
(15001, 1008, 4001, 3, 4, 75.00, '2026-08-28 20:30:00'),
(15002, 1009, 4001, 2, 4, 50.00, '2026-08-27 19:15:00'),
(15003, 1010, 4001, 4, 4, 100.00, '2026-08-29 21:00:00'),
(15004, 1011, 4001, 1, 4, 25.00, '2026-08-26 18:45:00'),
(15005, 1008, 4002, 2, 3, 66.67, '2026-08-28 21:10:00'),
(15006, 1009, 4002, 1, 3, 33.33, '2026-08-27 20:00:00'),
(15007, 1010, 4004, 2, 3, 66.67, '2026-08-29 22:00:00'),
(15008, 1011, 4004, 1, 3, 33.33, '2026-08-25 19:30:00')
ON DUPLICATE KEY UPDATE id=id;

