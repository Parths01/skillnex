package com.learnova.service;

import com.learnova.model.School;
import com.learnova.repository.SchoolRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class SchoolService {
    private final SchoolRepository schoolRepository;
    public SchoolService(SchoolRepository schoolRepository) { this.schoolRepository = schoolRepository; }

    public School create(School school) { return schoolRepository.save(school); }
    public List<School> getAll() { return schoolRepository.findAll(); }
    public Optional<School> getById(Long id) { return schoolRepository.findById(id); }
    public Optional<School> update(Long id, School updated) {
        return schoolRepository.findById(id).map(s -> {
            s.setName(updated.getName()); s.setAddress(updated.getAddress());
            s.setEmail(updated.getEmail()); s.setPhone(updated.getPhone());
            return schoolRepository.save(s);
        });
    }
}
