package com.learnova.repository;

import com.learnova.model.LearnerEducationProfile;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LearnerEducationRepository extends JpaRepository<LearnerEducationProfile, Long> {}
