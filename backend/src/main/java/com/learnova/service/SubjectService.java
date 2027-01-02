package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.model.Topic;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import com.learnova.dto.CreateTopicRequest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import java.util.Optional;

@Service
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final ClassRepository classRepository;
    private final UserRepository userRepository;

    private final JdbcTemplate jdbc;
    private final EnrollmentRepository enrollments;

    public SubjectService(SubjectRepository subjectRepository, TopicRepository topicRepository,
                          ClassRepository classRepository, UserRepository userRepository, JdbcTemplate jdbc, EnrollmentRepository enrollments) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
        this.jdbc = jdbc;
        this.enrollments = enrollments;
    }

    public Subject create(Subject subject) {
        if (subject.getClassId() != null && !classRepository.existsById(subject.getClassId())) {
            throw new ResourceNotFoundException();
        }
        if (subject.getTeacherId() != null) {
            User teacher = userRepository.findById(subject.getTeacherId()).orElseThrow(ResourceNotFoundException::new);
            if (!"teacher".equalsIgnoreCase(teacher.getRole()) || !Boolean.TRUE.equals(teacher.getIsActive())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Subject teacher must be an active teacher");
            }
        }
        subject.setName(subject.getName().trim());
        return subjectRepository.save(subject);
    }
    public List<Subject> getVisibleSubjects(User user, boolean admin) {
        if (admin) return getAll();
        var classes = enrollments.findByStudentId(user.getId()).stream().map(e -> e.getClassId()).collect(java.util.stream.Collectors.toSet());
        return getAll().stream().filter(subject -> subject.getClassId() == null
                || ("teacher".equalsIgnoreCase(user.getRole()) && user.getId().equals(subject.getTeacherId()))
                || ("student".equalsIgnoreCase(user.getRole()) && classes.contains(subject.getClassId()))).toList();
    }
    public List<Subject> getAll() { return subjectRepository.findAll(); }
    public Optional<Subject> getById(Long id) { return subjectRepository.findById(id); }
    public List<Topic> getTopics(Long subjectId) {
        subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
        return topicRepository.findBySubjectIdOrderByOrderIndex(subjectId);
    }
    public Topic addTopic(Long subjectId, Topic topic) {
        subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
        topic.setSubjectId(subjectId);
        topic.setTitle(topic.getTitle().trim());
        return topicRepository.save(topic);
    }

    @Transactional
    public Subject edit(Long id, String name, String description) {
        Subject subject = subjectRepository.lockById(id).orElseThrow(ResourceNotFoundException::new);
        subject.setName(name.trim());
        subject.setDescription(description);
        return subjectRepository.save(subject);
    }

    @Transactional
    public Topic editTopic(Long subjectId, Long topicId, CreateTopicRequest request) {
        Topic topic = lockedTopic(subjectId, topicId);
        topic.setTitle(request.title().trim());
        topic.setDescription(request.description());
        if (request.orderIndex() != null) topic.setOrderIndex(request.orderIndex());
        return topicRepository.save(topic);
    }

    @Transactional
    public void deleteUnusedSubject(Long subjectId) {
        Subject subject = subjectRepository.lockById(subjectId).orElseThrow(ResourceNotFoundException::new);
        // Retain assessment, doubt, progress, and study history. Restrict deletion
        // even where the original schema allows cascading deletes or nulling FKs.
        if (hasReferences(subjectId, "subject_id", List.of("topics", "exams", "questions", "doubts", "progress_tracking", "subject_materials", "assignments"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Remove unused study materials and topics first; subjects linked to learning history cannot be deleted.");
        }
        subjectRepository.delete(subject);
    }

    @Transactional
    public void deleteUnusedTopic(Long subjectId, Long topicId) {
        Topic topic = lockedTopic(subjectId, topicId);
        if (hasReferences(topicId, "topic_id", List.of("ai_notes", "quizzes", "topic_completions", "subject_materials"))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This topic has linked material, notes, quizzes or progress and cannot be deleted.");
        }
        topicRepository.delete(topic);
    }

    private Topic lockedTopic(Long subjectId, Long topicId) {
        return topicRepository.lockById(topicId).filter(topic -> subjectId.equals(topic.getSubjectId()))
                .orElseThrow(ResourceNotFoundException::new);
    }

    private boolean hasReferences(Long id, String column, List<String> tables) {
        // All table and column names above are fixed application constants, never user input.
        return tables.stream().anyMatch(table -> Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM " + table + " WHERE " + column + " = ?)", Boolean.class, id)));
    }
}
