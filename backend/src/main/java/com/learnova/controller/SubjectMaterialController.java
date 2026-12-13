package com.learnova.controller;

import com.learnova.dto.SubjectMaterialResponse;
import com.learnova.model.SubjectMaterial;
import com.learnova.repository.SubjectMaterialRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.service.ResourceAuthorizationService;
import com.learnova.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@Validated
@SecurityRequirement(name = "bearerAuth")
public class SubjectMaterialController {
    private final SubjectMaterialRepository materialRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final ResourceAuthorizationService authorizationService;

    public SubjectMaterialController(
            SubjectMaterialRepository materialRepository,
            SubjectRepository subjectRepository,
            TopicRepository topicRepository,
            ResourceAuthorizationService authorizationService) {
        this.materialRepository = materialRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/{subjectId}/materials")
    public List<SubjectMaterialResponse> list(@PathVariable Long subjectId) {
        return materialRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId).stream().map(SubjectMaterialResponse::from).toList();
    }

    @GetMapping("/{subjectId}/materials/{materialId}/content")
    public ResponseEntity<String> content(
            @PathVariable Long subjectId, @PathVariable Long materialId, Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, subjectId);
        return materialRepository.findById(materialId)
            .filter(material -> material.getSubjectId().equals(subjectId))
            .map(material -> ResponseEntity.ok(material.getExtractedText()))
            .orElseThrow(ResourceNotFoundException::new);
    }

    @PostMapping(value = "/{subjectId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SubjectMaterialResponse> upload(
            @PathVariable Long subjectId,
            @RequestParam(required = false) Long topicId,
            @RequestParam @NotBlank @Size(max = 255) String title,
            @RequestPart("file") MultipartFile file,
            Authentication authentication) throws IOException {
        authorizationService.requireSubjectStaff(authentication, subjectId);
        subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
        Long userId = authorizationService.currentUser(authentication).getId();
        if (topicId != null && topicRepository.findById(topicId)
                .filter(topic -> topic.getSubjectId().equals(subjectId)).isEmpty()) {
            throw new ResourceNotFoundException();
        }
        if (file.isEmpty() || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A non-empty PDF is required");
        }
        String text;
        try (var document = Loader.loadPDF(file.getBytes())) {
            text = new PDFTextStripper().getText(document).trim();
        } catch (IOException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded file is not a readable PDF", exception);
        }
        if (text.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "The uploaded PDF contains no readable text");
        }
        if (text.length() > 120_000) text = text.substring(0, 120_000);
        SubjectMaterial saved = materialRepository.save(new SubjectMaterial(subjectId, topicId, title.trim(), file.getOriginalFilename(), text, userId));
        return ResponseEntity.status(HttpStatus.CREATED).body(SubjectMaterialResponse.from(saved));
    }
}
