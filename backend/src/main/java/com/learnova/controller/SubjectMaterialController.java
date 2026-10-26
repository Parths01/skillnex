package com.learnova.controller;

import com.learnova.dto.SubjectMaterialResponse;
import com.learnova.model.Subject;
import com.learnova.model.SubjectMaterial;
import com.learnova.repository.SubjectMaterialRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectMaterialController {
    private final SubjectMaterialRepository materialRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public SubjectMaterialController(SubjectMaterialRepository materialRepository, SubjectRepository subjectRepository, UserRepository userRepository) {
        this.materialRepository = materialRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    @GetMapping("/{subjectId}/materials")
    public List<SubjectMaterialResponse> list(@PathVariable Long subjectId) {
        return materialRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId).stream().map(SubjectMaterialResponse::from).toList();
    }

    @GetMapping("/{subjectId}/materials/{materialId}/content")
    public ResponseEntity<String> content(@PathVariable Long subjectId, @PathVariable Long materialId) {
        return materialRepository.findById(materialId)
            .filter(material -> material.getSubjectId().equals(subjectId))
            .map(material -> ResponseEntity.ok(material.getExtractedText()))
            .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping(value = "/{subjectId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SubjectMaterialResponse> upload(
            @PathVariable Long subjectId,
            @RequestParam(required = false) Long topicId,
            @RequestParam String title,
            @RequestPart("file") MultipartFile file,
            Authentication authentication) throws IOException {
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(() -> new IllegalArgumentException("Subject not found"));
        Long userId = userRepository.findByEmail(authentication.getName()).orElseThrow().getId();
        if (file.isEmpty() || !"application/pdf".equalsIgnoreCase(file.getContentType())) return ResponseEntity.badRequest().build();
        String text;
        try (var document = Loader.loadPDF(file.getBytes())) {
            text = new PDFTextStripper().getText(document).trim();
        }
        if (text.isBlank()) return ResponseEntity.badRequest().build();
        if (text.length() > 120_000) text = text.substring(0, 120_000);
        SubjectMaterial saved = materialRepository.save(new SubjectMaterial(subjectId, topicId, title.trim(), file.getOriginalFilename(), text, userId));
        return ResponseEntity.ok(SubjectMaterialResponse.from(saved));
    }
}
