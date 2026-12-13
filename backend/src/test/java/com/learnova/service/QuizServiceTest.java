package com.learnova.service;

import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.QuizRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QuizServiceTest {

    @Mock
    private QuizRepository quizRepository;
    @Mock
    private QuestionRepository questionRepository;
    @InjectMocks
    private QuizService quizService;

    @Test
    void submitQuizScoresCaseInsensitiveAnswersAndDefaultsMissingMarks() {
        Quiz quiz = Quiz.builder().id(5L).title("Algebra").totalMarks(10).build();
        when(quizRepository.findById(5L)).thenReturn(Optional.of(quiz));
        when(questionRepository.findByQuizId(5L)).thenReturn(List.of(
                question(1L, "A", 2),
                question(2L, "B", null),
                question(3L, "C", 3)
        ));

        Map<String, Object> result = quizService.submitQuiz(5L, Map.of("1", " a ", "2", "D"));

        assertEquals("Algebra", result.get("quizTitle"));
        assertEquals(2, result.get("score"));
        assertEquals(6, result.get("totalMarks"));
        assertEquals(33.33, result.get("percentage"));
        List<?> review = (List<?>) result.get("review");
        assertEquals(3, review.size());
        assertEquals(true, ((Map<?, ?>) review.get(0)).get("isCorrect"));
        assertEquals(false, ((Map<?, ?>) review.get(1)).get("isCorrect"));
        assertEquals(null, ((Map<?, ?>) review.get(2)).get("studentAnswer"));
    }

    @Test
    void submitQuizUsesFallbackTitleAndConfiguredTotalWhenThereAreNoQuestions() {
        when(quizRepository.findById(6L)).thenReturn(Optional.empty());
        when(questionRepository.findByQuizId(6L)).thenReturn(List.of());

        Map<String, Object> result = quizService.submitQuiz(6L, null);

        assertEquals("Quiz", result.get("quizTitle"));
        assertEquals(0, result.get("score"));
        assertEquals(0, result.get("totalMarks"));
        assertEquals(0.0, result.get("percentage"));
    }

    @Test
    void delegatesQuizAndQuestionLookups() {
        Quiz quiz = Quiz.builder().id(1L).build();
        when(quizRepository.findById(1L)).thenReturn(Optional.of(quiz));

        assertEquals(Optional.of(quiz), quizService.getById(1L));
        quizService.getByTopicId(2L);
        quizService.getQuestionsForQuiz(1L);
        verify(quizRepository).findByTopicId(2L);
        verify(questionRepository).findByQuizId(1L);
    }

    private Question question(Long id, String correctOption, Integer marks) {
        return Question.builder()
                .id(id)
                .questionText("Question " + id)
                .optionA("A")
                .optionB("B")
                .optionC("C")
                .optionD("D")
                .correctOption(correctOption)
                .marks(marks)
                .build();
    }
}
