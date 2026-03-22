package com.learnova.repository;

import com.learnova.model.School;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface SchoolRepository extends JpaRepository<School, Long> {
    List<School> findByIsActiveTrue();
    List<School> findByAdminId(Long adminId);
}
