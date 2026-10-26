package com.learnova.repository;

import com.learnova.model.SubjectMaterial;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface SubjectMaterialRepository extends JpaRepository<SubjectMaterial, Long> {
    List<SubjectMaterial> findBySubjectIdOrderByCreatedAtDesc(Long subjectId);
}
