package com.learnova.service;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class SubjectService {
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;

    public SubjectService(SubjectRepository subjectRepository, TopicRepository topicRepository) {
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
    }

    public Subject create(Subject subject) { return subjectRepository.save(subject); }
    public List<Subject> getAll() { return subjectRepository.findAll(); }
    public Optional<Subject> getById(Long id) { return subjectRepository.findById(id); }
    public List<Topic> getTopics(Long subjectId) { return topicRepository.findBySubjectIdOrderByOrderIndex(subjectId); }
    public Topic addTopic(Long subjectId, Topic topic) { topic.setSubjectId(subjectId); return topicRepository.save(topic); }
}
