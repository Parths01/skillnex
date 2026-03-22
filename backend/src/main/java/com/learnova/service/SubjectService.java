package com.learnova.service;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class SubjectService {

    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;

    public SubjectService(SubjectRepository subjectRepository, TopicRepository topicRepository) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
    }

    public List<Subject> getAllSubjects() {
        return subjectRepository.findAll();
    }

    public Optional<Subject> getSubject(UUID id) {
        return subjectRepository.findById(id);
    }

    public Subject createSubject(Subject subject) {
        return subjectRepository.save(subject);
    }

    public List<Topic> getTopics(UUID subjectId) {
        return topicRepository.findBySubjectIdOrderByOrderIndex(subjectId);
    }

    public Topic addTopic(UUID subjectId, Topic topic) {
        topic.setSubjectId(subjectId);
        return topicRepository.save(topic);
    }
}
