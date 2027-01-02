package com.learnova.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.util.UUID;

public record ClassAnnouncementRequest(
        @NotNull @Positive Long classId,
        @NotNull UUID requestId,
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 2000) String body,
        LocalDate dueDate) {}
