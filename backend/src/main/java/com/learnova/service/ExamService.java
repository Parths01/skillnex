package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.repository.ExamRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class ExamService {

    private final ExamRepository examRepository;

    public ExamService(ExamRepository examRepository) {
        this.examRepository = examRepository;
    }

    public Exam createExam(Exam exam) {
        exam.setStatus("draft");
        return examRepository.save(exam);
    }

    public Optional<Exam> getExam(UUID id) {
        return examRepository.findById(id);
    }

    public List<Exam> getExamsBySubject(UUID subjectId) {
        return examRepository.findBySubjectId(subjectId);
    }

    public Exam scheduleExam(UUID id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exam not found: " + id));
        exam.setStatus("scheduled");
        return examRepository.save(exam);
    }

    public Exam activateExam(UUID id) {
        Exam exam = examRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Exam not found: " + id));
        exam.setStatus("active");
        return examRepository.save(exam);
    }
}
