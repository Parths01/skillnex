package com.learnova.repository;

import com.learnova.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.repository.query.Param;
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

    @Query("""
            SELECT u FROM User u
            WHERE (:allRoles = true OR LOWER(u.role) IN :roles)
              AND (:allStatuses = true OR COALESCE(u.isActive, false) = :active)
              AND (:query = '' OR LOCATE(:query, LOWER(COALESCE(u.fullName, ''))) > 0
                   OR LOCATE(:query, LOWER(u.email)) > 0)
            """)
    Page<User> findAdminDirectory(@Param("allRoles") boolean allRoles, @Param("roles") List<String> roles,
                                  @Param("allStatuses") boolean allStatuses, @Param("active") boolean active,
                                  @Param("query") String query, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT u FROM User u WHERE u.id = :id")
    Optional<User> findAdminUpdateTarget(@Param("id") Long id);

    long countByIsActiveTrue();

    @Query("SELECT COUNT(u) FROM User u WHERE LOWER(u.role) IN :roles")
    long countAdminDirectoryRoles(@Param("roles") List<String> roles);
}
