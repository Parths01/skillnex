package com.learnova.service;

import com.learnova.dto.DoubtRequest;
import com.learnova.model.Doubt;
import com.learnova.repository.DoubtRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class DoubtService {

    private final DoubtRepository doubtRepository;
    private final GeminiService geminiService;

    public DoubtService(DoubtRepository doubtRepository, GeminiService geminiService) {
        this.doubtRepository = doubtRepository;
        this.geminiService = geminiService;
    }

    public Doubt submitDoubt(DoubtRequest request) {
        String aiAnswer;
        try {
            aiAnswer = solveWithAI(request.getQuestion(), request.getSubjectName());
        } catch (com.learnova.exception.AcademicAiUnavailableException unavailable) {
            aiAnswer = null; // A genuine permitted doubt can still be queued for teacher review.
        }

        Doubt doubt = Doubt.builder()
            .studentId(request.getStudentId())
            .subjectId(request.getSubjectId())
            .question(request.getQuestion())
            .imageUrl(request.getImageUrl())
            .aiAnswer(aiAnswer)
            .status(aiAnswer != null ? "answered" : "open")
            .build();

        return doubtRepository.save(doubt);
    }

    public List<Doubt> getAllDoubts() {
        return doubtRepository.findAll();
    }

    public Optional<Doubt> getDoubt(Long id) {
        return doubtRepository.findById(id);
    }

    public List<Doubt> getStudentDoubts(Long studentId) {
        return doubtRepository.findByStudentId(studentId);
    }

    public Optional<Doubt> answerDoubt(Long id, String teacherAnswer) {
        return doubtRepository.findById(id).map(doubt -> {
            doubt.setTeacherAnswer(teacherAnswer);
            doubt.setStatus("answered");
            return doubtRepository.save(doubt);
        });
    }

    public Optional<Doubt> solveWithAI(Long id) {
        return doubtRepository.findById(id).map(doubt -> {
            String aiAnswer = solveWithAI(doubt.getQuestion(), doubt.getSubjectName());
            if (aiAnswer == null || aiAnswer.isBlank()) {
                throw new IllegalStateException("AI could not generate an answer");
            }
            doubt.setAiAnswer(aiAnswer);
            if (doubt.getTeacherAnswer() == null || doubt.getTeacherAnswer().isBlank()) {
                doubt.setStatus("open");
            }
            return doubtRepository.save(doubt);
        });
    }

    private String solveWithAI(String question, String subjectName) {
        AcademicAiPolicy.requireText(question, 4000);
        if (subjectName != null && !subjectName.isBlank()) AcademicAiPolicy.requireText(subjectName, 120);
        String prompt = String.format(
            "A student has a doubt in %s: \"%s\". " +
            "Provide a clear, step-by-step explanation suitable for a student. " +
            "Use simple language and examples. If it's a math/science problem, show all working steps.",
            subjectName != null ? subjectName : "their subject", question
        );
        return geminiService.chat(prompt);
    }
}
