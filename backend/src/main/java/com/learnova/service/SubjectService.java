package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.model.Topic;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Optional;

@Service
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final ClassRepository classRepository;
    private final UserRepository userRepository;

    public SubjectService(SubjectRepository subjectRepository, TopicRepository topicRepository,
                          ClassRepository classRepository, UserRepository userRepository) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.classRepository = classRepository;
        this.userRepository = userRepository;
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
        return subjectRepository.save(subject);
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
        return topicRepository.save(topic);
    }
}
