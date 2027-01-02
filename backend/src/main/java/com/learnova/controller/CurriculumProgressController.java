package com.learnova.controller;

import com.learnova.dto.CurriculumProgressResponse;
import com.learnova.service.CurriculumProgressService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/curriculum/progress")
@SecurityRequirement(name = "bearerAuth")
public class CurriculumProgressController {
    private final CurriculumProgressService progress;

    public CurriculumProgressController(CurriculumProgressService progress) {
        this.progress = progress;
    }

    @GetMapping
    public List<CurriculumProgressResponse> list(Authentication authentication) {
        return progress.list(authentication);
    }

    @PutMapping("/{chapterId}")
    public CurriculumProgressResponse completion(Authentication authentication, @PathVariable String chapterId,
                                                 @RequestBody Map<String, Object> body) {
        if (!body.keySet().equals(Set.of("completed")) || !(body.get("completed") instanceof Boolean completed)) {
            throw invalid();
        }
        return progress.completion(authentication, chapterId, completed);
    }

    @PostMapping("/{chapterId}/practice")
    public CurriculumProgressResponse practice(Authentication authentication, @PathVariable String chapterId,
                                               @RequestBody Map<String, Object> body) {
        if (!body.keySet().equals(Set.of("correctAnswers", "totalQuestions"))) throw invalid();
        int correct = integerValue(body.get("correctAnswers"));
        int total = integerValue(body.get("totalQuestions"));
        return progress.practice(authentication, chapterId, correct, total);
    }

    private int integerValue(Object raw) {
        // Reject numeric strings, booleans and floating-point coercion.
        if (!(raw instanceof Integer || raw instanceof Long || raw instanceof java.math.BigInteger)) throw invalid();
        long value;
        try {
            value = raw instanceof java.math.BigInteger number ? number.longValueExact() : ((Number) raw).longValue();
        } catch (ArithmeticException invalidNumber) {
            throw invalid();
        }
        if (value < 0 || value > 32) throw invalid();
        return (int) value;
    }

    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid curriculum progress request");
    }
}
