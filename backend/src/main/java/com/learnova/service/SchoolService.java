package com.learnova.service;

import com.learnova.model.School;
import com.learnova.repository.SchoolRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SchoolService {

    private final SchoolRepository schoolRepository;

    public SchoolService(SchoolRepository schoolRepository) {
        this.schoolRepository = schoolRepository;
    }

    public School register(School school) {
        return schoolRepository.save(school);
    }

    public Optional<School> getSchool(UUID id) {
        return schoolRepository.findById(id);
    }

    public List<School> getAllSchools() {
        return schoolRepository.findAll();
    }

    public List<School> getActiveSchools() {
        return schoolRepository.findByIsActiveTrue();
    }

    public School update(UUID id, School updated) {
        School existing = schoolRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("School not found: " + id));
        existing.setName(updated.getName());
        existing.setAddress(updated.getAddress());
        existing.setEmail(updated.getEmail());
        existing.setPhone(updated.getPhone());
        existing.setLogoUrl(updated.getLogoUrl());
        return schoolRepository.save(existing);
    }
}
