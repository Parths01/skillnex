package com.learnova.repository;

import com.learnova.model.ClassAnnouncement;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ClassAnnouncementRepository extends JpaRepository<ClassAnnouncement, Long> {
    Optional<ClassAnnouncement> findByAuthorIdAndRequestKey(Long authorId, String requestKey);

    @Query("""
        select a from ClassAnnouncement a
        where (:classId = 0L or a.classId = :classId)
          and exists (select s.id from Subject s where s.classId = a.classId and s.teacherId = :actorId)
          and exists (select u.id from User u where u.id = a.authorId and u.isActive = true and lower(u.role) = 'teacher')
          and exists (select authorSubject.id from Subject authorSubject
              where authorSubject.classId = a.classId and authorSubject.teacherId = a.authorId)
        """)
    Page<ClassAnnouncement> teacherClassNotices(@Param("actorId") Long actorId, @Param("classId") Long classId, Pageable page);

    @Query("""
        select a from ClassAnnouncement a
        where a.withdrawnAt is null and (:classId = 0L or a.classId = :classId)
          and exists (select e.id from Enrollment e where e.classId = a.classId and e.studentId = :actorId)
          and exists (select u.id from User u where u.id = a.authorId and u.isActive = true and lower(u.role) = 'teacher')
          and exists (select authorSubject.id from Subject authorSubject
              where authorSubject.classId = a.classId and authorSubject.teacherId = a.authorId)
        """)
    Page<ClassAnnouncement> studentClassNotices(@Param("actorId") Long actorId, @Param("classId") Long classId, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ClassAnnouncement a where a.id = :id")
    Optional<ClassAnnouncement> lockById(@Param("id") Long id);
}
