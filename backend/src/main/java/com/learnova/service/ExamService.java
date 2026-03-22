package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.repository.ExamRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class ExamService {
    private final ExamRepository examRepository;
    public ExamService(ExamRepository examRepository) { this.examRepository = examRepository; }

    public Exam create(Exam exam) { return examRepository.save(exam); }
    public Optional<Exam> getById(Long id) { return examRepository.findById(id); }
    public List<Exam> getBySubjectId(Long subjectId) { return examRepository.findBySubjectId(subjectId); }
    public Optional<Exam> schedule(Long id) {
        return examRepository.findById(id).map(e -> {
            e.setStatus("scheduled");
            return examRepository.save(e);
        });
    }
}
