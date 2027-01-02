package com.learnova.controller;

import com.learnova.service.TeacherAnalyticsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/teacher/analytics")
@SecurityRequirement(name="bearerAuth")
public class TeacherAnalyticsController {
    private final TeacherAnalyticsService analytics;
    public TeacherAnalyticsController(TeacherAnalyticsService analytics){this.analytics=analytics;}
    @GetMapping public TeacherAnalyticsService.Analytics get(Authentication authentication){return analytics.analytics(authentication);}
}
