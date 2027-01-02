package com.learnova.dto;

import com.learnova.model.SubjectMaterial;

public record SubjectMaterialResponse(Long id, Long subjectId, Long topicId, String title, String fileName, boolean textNote) {
    public static SubjectMaterialResponse from(SubjectMaterial material) {
        return new SubjectMaterialResponse(material.getId(), material.getSubjectId(), material.getTopicId(), material.getTitle(), material.getFileName(), material.isTextNote());
    }
}
