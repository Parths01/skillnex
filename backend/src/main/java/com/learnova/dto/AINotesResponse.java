package com.learnova.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class AINotesResponse {
    private String content;
    private String noteType;
    private String topicId;
    private boolean success;
    private String error;
}
