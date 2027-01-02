-- A publication is a reviewed, immutable copy of a private source material.
-- Source deletion withdraws the published copy. One publication per source.
CREATE TABLE material_publications (
    material_id BIGINT PRIMARY KEY,
    subject_id BIGINT NOT NULL,
    class_id BIGINT NOT NULL,
    teacher_id BIGINT NOT NULL,
    title VARCHAR(255) NOT NULL,
    content TEXT NOT NULL,
    format VARCHAR(16) NOT NULL,
    review_digest VARCHAR(64) NOT NULL,
    published_at TIMESTAMP NOT NULL,
    CONSTRAINT fk_publication_material FOREIGN KEY (material_id) REFERENCES subject_materials(id) ON DELETE CASCADE,
    CONSTRAINT fk_publication_subject FOREIGN KEY (subject_id) REFERENCES subjects(id) ON DELETE CASCADE,
    CONSTRAINT fk_publication_class FOREIGN KEY (class_id) REFERENCES classes(id) ON DELETE CASCADE,
    CONSTRAINT fk_publication_teacher FOREIGN KEY (teacher_id) REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT ck_publication_format CHECK (format IN ('NOTE', 'PDF_TEXT'))
);
CREATE INDEX idx_publication_class_time ON material_publications(class_id, published_at);
CREATE INDEX idx_publication_subject ON material_publications(subject_id);
