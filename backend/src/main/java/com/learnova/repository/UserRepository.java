package com.learnova.repository;

import com.learnova.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    List<User> findByRole(String role);
    Page<User> findByRoleIn(List<String> roles, Pageable pageable);
    List<User> findByIsActiveTrueOrderByFullNameAsc();
    boolean existsByEmail(String email);
}
