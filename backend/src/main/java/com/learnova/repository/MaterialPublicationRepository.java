package com.learnova.repository;

import com.learnova.model.MaterialPublication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;
import java.time.LocalDateTime;

public interface MaterialPublicationRepository extends JpaRepository<MaterialPublication, Long> {
    interface StudentRow {
        Long getMaterialId();
        String getTitle();
        String getSubjectName();
        String getClassName();
        String getFormat();
        LocalDateTime getPublishedAt();
    }
    interface StudentDetail extends StudentRow { String getContent(); }

    String JOINS = """
        from MaterialPublication p
          join Subject s on s.id=p.subjectId and s.classId=p.classId and s.teacherId=p.teacherId
          join ClassEntity c on c.id=p.classId
          join SubjectMaterial m on m.id=p.materialId and m.subjectId=s.id and m.uploadedBy=p.teacherId
          join Enrollment e on e.classId=c.id
        where e.studentId=:student
        """;
    String FIELDS = """
        select p.materialId as materialId, p.title as title, s.name as subjectName, c.name as className,
          p.format as format, p.publishedAt as publishedAt
        """;

    @Query(value = FIELDS + JOINS + " order by p.publishedAt desc, p.materialId desc",
            countQuery = "select count(p) " + JOINS)
    Page<StudentRow> visibleTo(@Param("student") Long student, Pageable pageable);

    @Query(FIELDS + ", p.content as content " + JOINS + " and p.materialId=:id")
    Optional<StudentDetail> visibleDetail(@Param("student") Long student, @Param("id") Long id);
}
