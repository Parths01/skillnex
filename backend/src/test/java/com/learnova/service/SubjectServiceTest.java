package com.learnova.service;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SubjectServiceTest {

    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private TopicRepository topicRepository;
    @InjectMocks
    private SubjectService subjectService;

    @Test
    void delegatesSubjectAndTopicOperationsAndAssociatesNewTopics() {
        Subject subject = Subject.builder().id(2L).name("Science").build();
        Topic topic = Topic.builder().id(3L).title("Motion").build();
        when(subjectRepository.save(subject)).thenReturn(subject);
        when(subjectRepository.findAll()).thenReturn(List.of(subject));
        when(subjectRepository.findById(2L)).thenReturn(Optional.of(subject));
        when(topicRepository.findBySubjectIdOrderByOrderIndex(2L)).thenReturn(List.of(topic));
        when(topicRepository.save(topic)).thenReturn(topic);

        assertEquals(subject, subjectService.create(subject));
        assertEquals(List.of(subject), subjectService.getAll());
        assertEquals(Optional.of(subject), subjectService.getById(2L));
        assertEquals(List.of(topic), subjectService.getTopics(2L));
        assertEquals(topic, subjectService.addTopic(2L, topic));
        assertEquals(2L, topic.getSubjectId());
    }
}
