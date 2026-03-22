package com.learnova.dto;

import lombok.Data;

@Data
public class DoubtRequest {
    private Long studentId;
    private Long subjectId;
    private String question;
    private String imageUrl;
    private String subjectName;
}
