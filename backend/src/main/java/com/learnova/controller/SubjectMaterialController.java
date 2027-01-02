package com.learnova.controller;

import com.learnova.dto.SubjectMaterialResponse;
import com.learnova.model.SubjectMaterial;
import com.learnova.repository.SubjectMaterialRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.service.ResourceAuthorizationService;
import com.learnova.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Positive;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.CacheControl;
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
    private static final int MAX_TEXT = 120_000;
    private static final long MAX_FILE = 5L * 1024 * 1024;
    private final SubjectMaterialRepository materialRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final ResourceAuthorizationService authorizationService;

    public SubjectMaterialController(SubjectMaterialRepository materialRepository, SubjectRepository subjectRepository,
                                     TopicRepository topicRepository, ResourceAuthorizationService authorizationService) {
        this.materialRepository = materialRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.authorizationService = authorizationService;
    }
    public record NoteRequest(@NotBlank @Size(max = 255) String title, @Positive Long topicId,
                              @NotBlank @Size(max = MAX_TEXT) String content) {}
    public record UpdateRequest(@NotBlank @Size(max = 255) String title, @Positive Long topicId,
                                @Size(max = MAX_TEXT) String content) {}

    @GetMapping("/{subjectId}/materials")
    public ResponseEntity<List<SubjectMaterialResponse>> list(@PathVariable Long subjectId, Authentication authentication) {
        staff(authentication, subjectId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(materialRepository.findBySubjectIdOrderByCreatedAtDesc(subjectId)
                .stream().map(SubjectMaterialResponse::from).toList());
    }

    @GetMapping("/{subjectId}/materials/{materialId}/content")
    public ResponseEntity<String> content(@PathVariable Long subjectId, @PathVariable Long materialId, Authentication authentication) {
        staff(authentication, subjectId);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.TEXT_PLAIN)
                .body(findMaterial(subjectId, materialId).getExtractedText());
    }

    @PostMapping(value = "/{subjectId}/materials", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<SubjectMaterialResponse> upload(@PathVariable Long subjectId, @RequestParam(required = false) Long topicId,
            @RequestParam @NotBlank @Size(max = 255) String title, @RequestPart("file") MultipartFile file, Authentication authentication) {
        staff(authentication, subjectId);
        validateTopic(subjectId, topicId);
        if (file.isEmpty() || file.getSize() > MAX_FILE || !"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw badRequest("A non-empty PDF of up to 5 MiB is required");
        }
        String original = file.getOriginalFilename();
        String name = original == null ? "" : original.replace('\\', '/').replaceAll("^.*/", "");
        if (name.length() > 255 || !name.toLowerCase(java.util.Locale.ROOT).endsWith(".pdf") || name.chars().anyMatch(Character::isISOControl)) {
            throw badRequest("A valid PDF filename is required");
        }
        String text;
        try (var document = Loader.loadPDF(file.getBytes())) {
            if (document.getNumberOfPages() > 200) throw badRequest("PDFs must have no more than 200 pages");
            text = new PDFTextStripper().getText(document).trim();
        } catch (IOException exception) {
            throw badRequest("The uploaded file is not a readable PDF");
        }
        if (text.isBlank() || text.length() > MAX_TEXT) throw badRequest("PDF must contain readable text of up to 120,000 characters");
        return create(subjectId, topicId, title, name, text, authentication);
    }

    @PostMapping("/{subjectId}/materials/notes")
    public ResponseEntity<SubjectMaterialResponse> createNote(@PathVariable Long subjectId, @Valid @RequestBody NoteRequest request,
                                                               Authentication authentication) {
        staff(authentication, subjectId);
        validateTopic(subjectId, request.topicId());
        return create(subjectId, request.topicId(), request.title(), SubjectMaterial.TEXT_NOTE_FILENAME, request.content().trim(), authentication);
    }

    @PutMapping("/{subjectId}/materials/{materialId}")
    public SubjectMaterialResponse update(@PathVariable Long subjectId, @PathVariable Long materialId, @Valid @RequestBody UpdateRequest request,
                                          Authentication authentication) {
        staff(authentication, subjectId);
        validateTopic(subjectId, request.topicId());
        SubjectMaterial material = findMaterial(subjectId, materialId);
        if (request.content() != null && (!material.isTextNote() || request.content().isBlank())) throw badRequest("Only non-empty teacher notes can be edited as text");
        material.update(request.title().trim(), request.topicId(), request.content() == null ? null : request.content().trim());
        return SubjectMaterialResponse.from(materialRepository.save(material));
    }

    @DeleteMapping("/{subjectId}/materials/{materialId}")
    public ResponseEntity<Void> delete(@PathVariable Long subjectId, @PathVariable Long materialId, Authentication authentication) {
        staff(authentication, subjectId);
        materialRepository.delete(findMaterial(subjectId, materialId));
        return ResponseEntity.noContent().build();
    }

    private ResponseEntity<SubjectMaterialResponse> create(Long subjectId, Long topicId, String title, String name, String content,
                                                            Authentication authentication) {
        Long user = authorizationService.currentUser(authentication).getId();
        var saved = materialRepository.save(new SubjectMaterial(subjectId, topicId, title.trim(), name, content, user));
        return ResponseEntity.status(HttpStatus.CREATED).body(SubjectMaterialResponse.from(saved));
    }
    private void staff(Authentication authentication, Long subjectId) {
        authorizationService.requireSubjectStaff(authentication, subjectId);
        subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
    }
    private void validateTopic(Long subjectId, Long topicId) {
        if (topicId != null && topicRepository.findById(topicId).filter(topic -> subjectId.equals(topic.getSubjectId())).isEmpty()) {
            throw new ResourceNotFoundException();
        }
    }
    private SubjectMaterial findMaterial(Long subjectId, Long materialId) {
        return materialRepository.findById(materialId).filter(material -> subjectId.equals(material.getSubjectId()))
                .orElseThrow(ResourceNotFoundException::new);
    }
    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
