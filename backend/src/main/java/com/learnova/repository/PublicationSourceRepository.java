package com.learnova.repository;

import com.learnova.model.SubjectMaterial;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.time.LocalDateTime;

public interface PublicationSourceRepository extends Repository<SubjectMaterial, Long> {
    interface TeacherRow {
        Long getMaterialId();
        Long getSubjectId();
        String getSubjectName();
        String getClassName();
        String getTitle();
        String getFileName();
        String getPublishedTitle();
        LocalDateTime getPublishedAt();
    }

    @Query(value = """
        select m.id as materialId, s.id as subjectId, s.name as subjectName, c.name as className,
          m.title as title, m.fileName as fileName, p.title as publishedTitle, p.publishedAt as publishedAt
        from SubjectMaterial m
          join Subject s on s.id=m.subjectId
          join ClassEntity c on c.id=s.classId
          left join MaterialPublication p on p.materialId=m.id and p.classId=c.id and p.teacherId=s.teacherId
        where m.uploadedBy=:teacher and s.teacherId=:teacher
        order by m.createdAt desc, m.id desc
        """, countQuery = """
        select count(m) from SubjectMaterial m
          join Subject s on s.id=m.subjectId
          join ClassEntity c on c.id=s.classId
          where m.uploadedBy=:teacher and s.teacherId=:teacher
        """)
    Page<TeacherRow> drafts(@Param("teacher") Long teacher, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from SubjectMaterial m where m.id = :id")
    Optional<SubjectMaterial> lockSource(@Param("id") Long id);
}
