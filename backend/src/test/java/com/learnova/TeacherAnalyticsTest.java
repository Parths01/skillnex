package com.learnova;

import com.learnova.model.*;
import com.learnova.repository.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest @AutoConfigureMockMvc @Transactional
class TeacherAnalyticsTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired EnrollmentRepository enrollments;
    @Autowired TopicRepository topics;
    @Autowired TopicCompletionRepository completions;
    @Autowired ExamRepository exams;
    @Autowired ExamAttemptRepository attempts;
    @Autowired ProctoringLogRepository logs;

    @Test @WithMockUser(username="analytics-teacher@example.test", roles="TEACHER")
    void restrictsCountsAndEventsToOwnedAssessmentsAndEnrolledLearners() throws Exception {
        var teacher=user("analytics-teacher@example.test","Analytics Teacher","teacher");
        var unrelatedTeacher=user("other-analytics-teacher@example.test","Foreign Teacher","teacher");
        var learner=user("analytics-student@example.test","Assigned Learner","student");
        var stranger=user("other-analytics-student@example.test","Foreign Learner","student");
        var classA=classes.saveAndFlush(ClassEntity.builder().name("Analytics A").build());
        var classB=classes.saveAndFlush(ClassEntity.builder().name("Analytics B").build());
        var subject=subjects.saveAndFlush(Subject.builder().name("Analytics Math").classId(classA.getId()).teacherId(teacher.getId()).build());
        var unrelated=subjects.saveAndFlush(Subject.builder().name("Foreign Subject").classId(classB.getId()).teacherId(unrelatedTeacher.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().studentId(learner.getId()).classId(classA.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().studentId(stranger.getId()).classId(classB.getId()).build());
        var topic=topics.saveAndFlush(Topic.builder().title("Topic One").subjectId(subject.getId()).build());
        topics.saveAndFlush(Topic.builder().title("Topic Two").subjectId(subject.getId()).build());
        completions.saveAndFlush(new TopicCompletion(learner.getId(),topic.getId(),LocalDateTime.now()));
        completions.saveAndFlush(new TopicCompletion(stranger.getId(),topic.getId(),LocalDateTime.now()));
        var ownExam=exams.saveAndFlush(Exam.builder().subjectId(subject.getId()).createdBy(teacher.getId()).title("Owned Exam").durationMinutes(30).totalMarks(100).status("active").isProctored(true).build());
        var foreignExam=exams.saveAndFlush(Exam.builder().subjectId(unrelated.getId()).createdBy(unrelatedTeacher.getId()).title("Foreign Exam").durationMinutes(30).totalMarks(100).status("active").isProctored(true).build());
        var scored=attempt(ownExam.getId(),learner.getId(),"completed",1,"[{\"marks\":2}]");
        attempt(ownExam.getId(),learner.getId(),"completed",50,null);
        attempt(ownExam.getId(),learner.getId(),"in_progress",0,null);
        attempt(ownExam.getId(),learner.getId(),"terminated",0,null);
        var outsider=attempt(ownExam.getId(),stranger.getId(),"completed",1,"[{\"marks\":1}]");
        var foreign=attempt(foreignExam.getId(),stranger.getId(),"completed",1,"[{\"marks\":1}]");
        event(scored,learner);event(outsider,stranger);event(foreign,stranger);
        mvc.perform(get("/api/teacher/analytics").with(IsolatedMockClient.address()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.summary.assignedStudents").value(1))
            .andExpect(jsonPath("$.summary.assignedSubjects").value(1))
            .andExpect(jsonPath("$.summary.examCount").value(1))
            .andExpect(jsonPath("$.summary.attempts").value(4))
            .andExpect(jsonPath("$.summary.submissions").value(2))
            .andExpect(jsonPath("$.summary.scoredSubmissions").value(1))
            .andExpect(jsonPath("$.summary.averageScorePercent").value(50))
            .andExpect(jsonPath("$.summary.passRatePercent").value(100))
            .andExpect(jsonPath("$.summary.inProgress").value(1))
            .andExpect(jsonPath("$.summary.terminated").value(1))
            .andExpect(jsonPath("$.subjects[0].completionPercent").value(50))
            .andExpect(jsonPath("$.monitoringEvents.length()").value(1))
            .andExpect(content().string(not(containsString("Foreign Learner"))))
            .andExpect(content().string(not(containsString("Foreign Exam"))))
            .andExpect(content().string(not(containsString("https://private.example.test/"))));
    }
    @Test @WithMockUser(username="analytics-teacher@example.test", roles="TEACHER")
    void classInsightsUseScoredSamplesAndActualEnrollmentWithoutGuessingMastery() throws Exception {
        var teacher=user("analytics-teacher@example.test","Analytics Teacher","teacher");
        var learner=user("insight-learner@example.test","Needs Review","student");
        var pending=user("insight-pending@example.test","No Attempt Yet","student");
        var outsider=user("insight-outsider@example.test","Outside Class","student");
        var classroom=classes.saveAndFlush(ClassEntity.builder().name("Insight Class").build());
        var subject=subjects.saveAndFlush(Subject.builder().name("Insight Math").classId(classroom.getId()).teacherId(teacher.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().studentId(learner.getId()).classId(classroom.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().studentId(pending.getId()).classId(classroom.getId()).build());
        var topic=topics.saveAndFlush(Topic.builder().title("Fractions").subjectId(subject.getId()).build());
        completions.saveAndFlush(new TopicCompletion(learner.getId(),topic.getId(),LocalDateTime.now()));
        completions.saveAndFlush(new TopicCompletion(outsider.getId(),topic.getId(),LocalDateTime.now()));
        var now=LocalDateTime.now(java.time.ZoneOffset.UTC);
        var scheduled=exams.saveAndFlush(Exam.builder().subjectId(subject.getId()).createdBy(teacher.getId()).title("Scheduled Fractions").durationMinutes(30).scheduledAt(now.minusDays(1)).status("active").build());
        var prior=exams.saveAndFlush(Exam.builder().subjectId(subject.getId()).createdBy(teacher.getId()).title("Prior Exam").durationMinutes(30).status("active").build());
        var good=attempt(prior.getId(),learner.getId(),"completed",2,"[{\"marks\":2}]");
        good.setCompletedAt(now.minusDays(2)); attempts.saveAndFlush(good);
        attempt(scheduled.getId(),learner.getId(),"completed",0,"[{\"marks\":2}]");
        var waiting=attempt(prior.getId(),pending.getId(),"in_progress",0,null);
        waiting.setDeadlineAt(now.minusMinutes(10)); attempts.saveAndFlush(waiting);
        attempt(scheduled.getId(),outsider.getId(),"completed",1,"[{\"marks\":1}]");
        mvc.perform(get("/api/teacher/analytics").with(IsolatedMockClient.address()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.insights.scoredClassSubmissions").value(2))
                .andExpect(jsonPath("$.insights.scoreDistribution[0].count").value(1))
                .andExpect(jsonPath("$.insights.scoreDistribution[3].count").value(1))
                .andExpect(jsonPath("$.insights.learnerFollowUps.length()").value(1))
                .andExpect(jsonPath("$.insights.learnerFollowUps[0].studentName").value("Needs Review"))
                .andExpect(jsonPath("$.insights.learnerFollowUps[0].scoredAttempts").value(2))
                .andExpect(jsonPath("$.insights.topicCoverageGaps[0].coveragePercent").value(50))
                .andExpect(jsonPath("$.insights.topicCoverageGaps[0].enrolledLearners").value(2))
                .andExpect(jsonPath("$.insights.scheduledExamCoverage[0].learnersWithCompletion").value(1))
                .andExpect(jsonPath("$.insights.scheduledExamCoverage[0].learnersWithAttempt").value(1))
                .andExpect(jsonPath("$.insights.scheduledExamCoverage[0].enrolledLearners").value(2))
                .andExpect(jsonPath("$.insights.elapsedInProgressDeadlines").value(1))
                .andExpect(content().string(not(containsString("Outside Class"))));
    }
    @Test @WithMockUser(roles="STUDENT") void studentCannotReadTeacherAnalytics() throws Exception {
        mvc.perform(get("/api/teacher/analytics").with(IsolatedMockClient.address())).andExpect(status().isForbidden());
    }
    private User user(String email,String name,String role){return users.saveAndFlush(User.builder().email(email).fullName(name).role(role).isActive(true).build());}
    private ExamAttempt attempt(Long exam,Long learner,String status,int score,String review){var a=ExamAttempt.builder().examId(exam).studentId(learner).status(status).score(score).completedAt("in_progress".equals(status)?null:LocalDateTime.now()).build();a.setReviewJson(review);return attempts.saveAndFlush(a);}
    private void event(ExamAttempt attempt,User student){logs.saveAndFlush(ProctoringLog.builder().examAttemptId(attempt.getId()).studentId(student.getId()).violationType("browser_event").warningCount(1).snapshotUrl("https://private.example.test/").build());}
}
