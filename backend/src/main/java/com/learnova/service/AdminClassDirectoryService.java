package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/** Admin-only operational projections. Class rosters omit phone, email, credentials and profile content. */
@Service
public class AdminClassDirectoryService {
    private final JdbcTemplate jdbc;
    private static final String LEARNER = "LOWER(u.role) IN ('student','student_self','student_school')";
    public AdminClassDirectoryService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    public record ClassSummary(Long id, String name, String gradeLevel, String academicYear,
                               long enrolledStudents, long subjects, long activeTeachers) {}
    public record RosterRow(Long id, String fullName, boolean isActive, LocalDateTime enrolledAt) {}
    public record SubjectAssignment(Long id, String name, Long teacherId, String teacherName, boolean teacherActive) {}

    public Page<ClassSummary> classes(String query, int page, int size) {
        PageRequest pagination = checkedPage(page, size);
        if (query.length() > 120) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Search must be at most 120 characters");
        String pattern = "%" + query.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
        long total = count("SELECT COUNT(*) FROM classes c WHERE LOWER(c.name) LIKE ? ESCAPE '!'", pattern);
        List<ClassSummary> rows = jdbc.query("""
                SELECT c.id,c.name,c.grade_level,c.academic_year,
                (SELECT COUNT(*) FROM enrollments e JOIN users u ON u.id=e.student_id WHERE e.class_id=c.id
                AND LOWER(u.role) IN ('student','student_self','student_school')) AS enrolled_students,
                (SELECT COUNT(*) FROM subjects s WHERE s.class_id=c.id) AS subject_count,
                (SELECT COUNT(DISTINCT s.teacher_id) FROM subjects s JOIN users t ON t.id=s.teacher_id
                 WHERE s.class_id=c.id AND LOWER(t.role)='teacher' AND t.is_active=TRUE) AS active_teachers
                FROM classes c WHERE LOWER(c.name) LIKE ? ESCAPE '!'
                ORDER BY LOWER(c.name),c.id LIMIT ? OFFSET ?
                """, (rs, row) -> new ClassSummary(rs.getLong("id"), rs.getString("name"), rs.getString("grade_level"),
                rs.getString("academic_year"), rs.getLong("enrolled_students"), rs.getLong("subject_count"), rs.getLong("active_teachers")),
                pattern, pagination.getPageSize(), pagination.getOffset());
        return new PageImpl<>(rows, pagination, total);
    }

    public Page<RosterRow> roster(long classId, int page, int size) {
        requireClass(classId);
        PageRequest pagination = checkedPage(page, size);
        String source = "FROM enrollments e JOIN users u ON u.id=e.student_id WHERE e.class_id=? AND " + LEARNER;
        long total = count("SELECT COUNT(*) " + source, classId);
        List<RosterRow> rows = jdbc.query("SELECT u.id,u.full_name,u.is_active,e.enrolled_at " + source
                        + " ORDER BY LOWER(COALESCE(u.full_name,'')),u.id LIMIT ? OFFSET ?",
                (rs, row) -> {
                    var enrolled = rs.getTimestamp("enrolled_at");
                    return new RosterRow(rs.getLong("id"), rs.getString("full_name"), rs.getBoolean("is_active"),
                            enrolled == null ? null : enrolled.toLocalDateTime());
                }, classId, pagination.getPageSize(), pagination.getOffset());
        return new PageImpl<>(rows, pagination, total);
    }

    public Page<SubjectAssignment> subjects(long classId, int page, int size) {
        requireClass(classId);
        PageRequest pagination = checkedPage(page, size);
        long total = count("SELECT COUNT(*) FROM subjects WHERE class_id=?", classId);
        List<SubjectAssignment> rows = jdbc.query("""
                SELECT s.id,s.name,t.id AS teacher_id,t.full_name AS teacher_name,t.is_active AS teacher_active
                FROM subjects s LEFT JOIN users t ON t.id=s.teacher_id AND LOWER(t.role)='teacher'
                WHERE s.class_id=? ORDER BY LOWER(s.name),s.id LIMIT ? OFFSET ?
                """, (rs, row) -> new SubjectAssignment(rs.getLong("id"), rs.getString("name"),
                rs.getObject("teacher_id", Long.class), rs.getString("teacher_name"), rs.getBoolean("teacher_active")),
                classId, pagination.getPageSize(), pagination.getOffset());
        return new PageImpl<>(rows, pagination, total);
    }

    private PageRequest checkedPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Page must be nonnegative; size must be between 1 and 100");
        }
        return PageRequest.of(page, size);
    }

    private void requireClass(long classId) {
        if (count("SELECT COUNT(*) FROM classes WHERE id=?", classId) == 0) throw new ResourceNotFoundException();
    }

    private long count(String sql, Object... values) {
        Long count = jdbc.queryForObject(sql, Long.class, values);
        return count == null ? 0 : count;
    }
}
