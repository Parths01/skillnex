package com.learnova.dto;

import lombok.Data;
import java.util.UUID;

@Data
public class DoubtRequest {
    private UUID studentId;
    private UUID subjectId;
    private String question;
    private String imageUrl;
    private String subjectName; // for AI answering context
}
