package com.learnova.controller;

import com.learnova.dto.EducationProfileRequest;
import com.learnova.dto.EducationProfileResponse;
import com.learnova.service.EducationProfileService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth/me/education")
@SecurityRequirement(name = "bearerAuth")
public class EducationProfileController {
    private final EducationProfileService education;
    public EducationProfileController(EducationProfileService education) { this.education = education; }

    @GetMapping
    public EducationProfileResponse get(Authentication authentication) {
        return education.getSelf(authentication);
    }

    @PutMapping
    public EducationProfileResponse update(Authentication authentication, @Valid @RequestBody EducationProfileRequest request) {
        return education.putSelf(authentication, request);
    }
}
