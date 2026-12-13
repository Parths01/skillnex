package com.learnova.dto;

import com.fasterxml.jackson.annotation.JsonAnySetter;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotNull;

import java.util.LinkedHashMap;
import java.util.Map;

public class SubmitExamAttemptRequest {
    @NotNull
    private Map<String, String> answers = new LinkedHashMap<>();

    @JsonProperty("answers")
    public void setAnswers(Map<String, String> answers) {
        this.answers = answers;
    }

    public Map<String, String> getAnswers() {
        return answers;
    }

    @JsonAnySetter
    public void addAnswer(String questionId, Object value) {
        answers.put(questionId, value == null ? "" : value.toString());
    }
}
