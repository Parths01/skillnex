package com.learnova.controller;

import com.learnova.dto.CurriculumRecommendationResponse;
import com.learnova.service.RecommendationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/curriculum/recommendations")
@SecurityRequirement(name = "bearerAuth")
public class CurriculumRecommendationController {
    private final RecommendationService service;
    public CurriculumRecommendationController(RecommendationService service) { this.service = service; }

    @GetMapping
    public CurriculumRecommendationResponse recommend(Authentication authentication,
            @RequestParam(required = false) Integer grade, @RequestParam(required = false) String stage,
            @RequestParam(required = false) String course, @RequestParam(required = false) String subject) {
        return service.recommend(authentication, grade, stage, course, subject);
    }
}
