ALTER TABLE exam_attempts ADD COLUMN deadline_at TIMESTAMP;
ALTER TABLE exam_attempts ADD COLUMN review_json TEXT;
CREATE INDEX idx_exam_attempt_student_exam ON exam_attempts(student_id, exam_id);
