package com.learnova.dto;

import lombok.Data;

@Data
public class AINotesRequest {
    private String topicName;
    private String gradeLevel;
    private String noteType; // summary, explanation, key_points, examples
    private String topicId;
}
