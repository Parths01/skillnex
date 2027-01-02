package com.learnova.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.sql.*;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TeacherAnalyticsService {
    private static final int RECENT_LIMIT = 20;
    private static final String STUDENT = "u.role IN ('student','student_self','student_school') AND u.is_active=TRUE";
    private static final String EXAM_SCOPE = " e.created_by=? AND (e.subject_id IS NULL OR s.teacher_id=?) ";
    private static final String ATTEMPT_SCOPE = " FROM exam_attempts a JOIN exams e ON e.id=a.exam_id LEFT JOIN subjects s ON s.id=e.subject_id LEFT JOIN classes c ON c.id=s.class_id JOIN users u ON u.id=a.student_id WHERE " + EXAM_SCOPE + " AND " + STUDENT + " AND (s.class_id IS NULL OR EXISTS (SELECT 1 FROM enrollments en WHERE en.student_id=a.student_id AND en.class_id=s.class_id)) ";
    private final JdbcTemplate jdbc;
    private final ObjectMapper mapper;
    private final ResourceAuthorizationService authorization;

    public TeacherAnalyticsService(JdbcTemplate jdbc, ObjectMapper mapper, ResourceAuthorizationService authorization) {
        this.jdbc=jdbc; this.mapper=mapper; this.authorization=authorization;
    }
    public record Analytics(Summary summary, List<SubjectStats> subjects, List<Result> recentResults, List<MonitoringEvent> monitoringEvents, Insights insights) {}
    public record Summary(long submissions, long scoredSubmissions, Double averageScorePercent, Double passRatePercent,
                          int studentsReached, long assignedStudents, long assignedSubjects, long examCount, long activeExams,
                          long subjectsCovered, long attempts, long inProgress, long terminated, long expired) {}
    public record SubjectStats(long id, String name, long submissions, long scoredSubmissions, int students,
                               Double averageScorePercent, Double passRatePercent, Long assignedStudents, Double completionPercent,
                               int topics, long recordedCompletions) {}
    public record Result(long attemptId, long examId, Long subjectId, String studentName, String subjectName, String examTitle,
                         Integer score, Integer totalMarks, Double percentage, String status, LocalDateTime completedAt) {}
    public record MonitoringEvent(long id, long attemptId, String examTitle, String studentName, String event, LocalDateTime loggedAt) {}
    public record Insights(long scoredClassSubmissions, List<ScoreBand> scoreDistribution,
                           List<TopicCoverage> topicCoverageGaps, List<LearnerFollowUp> learnerFollowUps,
                           List<ScheduledExamCoverage> scheduledExamCoverage, long elapsedInProgressDeadlines) {}
    public record ScoreBand(String label, long count) {}
    public record TopicCoverage(long topicId, String topicTitle, String subjectName, String className,
                                long recordedCompletions, long enrolledLearners, double coveragePercent) {}
    public record LearnerFollowUp(String studentName, String subjectName, String className, long scoredAttempts,
                                  long belowThresholdCount, double latestScorePercent, double averageScorePercent) {}
    public record ScheduledExamCoverage(long examId, String examTitle, String subjectName, String className,
                                        LocalDateTime scheduledAt, String status, long enrolledLearners,
                                        long learnersWithAttempt, long learnersWithCompletion) {}
    private record LearnerKey(long studentId, long subjectId) {}
    private static final class LearnerScores {
        final String student, subject, classroom;
        final double latest;
        long count, below;
        double sum;
        LearnerScores(String student, String subject, String classroom, double latest) {
            this.student=student; this.subject=subject; this.classroom=classroom; this.latest=latest;
        }
        void accept(double pct) { count++; sum+=pct; if(pct<40) below++; }
        LearnerFollowUp response() { return new LearnerFollowUp(student,subject,classroom,count,below,latest,round(sum/count)); }
    }
    private static final class Totals {
        long attempts, submissions, scored, passed, inProgress, terminated, expired;
        double accuracySum;
        final Set<Long> students = new HashSet<>();
        void accept(long student, String status, Double percentage) {
            attempts++;
            if ("completed".equals(status)) {
                submissions++; students.add(student);
                if (percentage!=null) { scored++; accuracySum+=percentage; if(percentage>=40) passed++; }
            } else if ("in_progress".equals(status)) inProgress++;
            else if ("terminated".equals(status)) terminated++;
            else if ("expired".equals(status)) expired++;
        }
        Double average() { return scored==0?null:round(accuracySum/scored); }
        Double passRate() { return scored==0?null:round(100.0*passed/scored); }
    }
    private record SubjectInfo(long id,String name,Long assignedStudents,int topics,long completions) {}
    private record ExamCounts(long total,long active,long subjects) {}
    private record Score(Integer score,Integer marks,Double percentage) {}
    @Transactional(readOnly=true)
    public Analytics analytics(Authentication authentication) {
        if(authentication==null || !authentication.isAuthenticated() || authentication.getAuthorities().stream().noneMatch(a->"ROLE_TEACHER".equals(a.getAuthority()))) throw new AccessDeniedException("Teacher access required");
        var teacher=authorization.currentUser(authentication);
        if(!"teacher".equals(teacher.getRole()) || !Boolean.TRUE.equals(teacher.getIsActive())) throw new AccessDeniedException("Active teacher access required");
        Long teacherId=teacher.getId();
        long assignedStudents=count("SELECT COUNT(DISTINCT en.student_id) FROM subjects s JOIN enrollments en ON en.class_id=s.class_id JOIN users u ON u.id=en.student_id WHERE s.teacher_id=? AND "+STUDENT,teacherId);
        long assignedSubjects=count("SELECT COUNT(*) FROM subjects WHERE teacher_id=?",teacherId);
        var exams=jdbc.queryForObject("SELECT COUNT(*) total,COALESCE(SUM(CASE WHEN (e.status='active' OR (e.status='scheduled' AND e.scheduled_at IS NOT NULL)) AND (e.scheduled_at IS NULL OR e.scheduled_at<=CURRENT_TIMESTAMP) THEN 1 ELSE 0 END),0) active,COUNT(DISTINCT e.subject_id) covered FROM exams e LEFT JOIN subjects s ON s.id=e.subject_id WHERE "+EXAM_SCOPE,(rs,n)->new ExamCounts(rs.getLong("total"),rs.getLong("active"),rs.getLong("covered")),teacherId,teacherId);
        List<SubjectInfo> subjects=jdbc.query("""
            SELECT s.id,s.name,s.class_id,
              (SELECT COUNT(*) FROM enrollments en JOIN users u ON u.id=en.student_id WHERE en.class_id=s.class_id AND u.role IN ('student','student_self','student_school') AND u.is_active=TRUE) learners,
              (SELECT COUNT(*) FROM topics t WHERE t.subject_id=s.id) topics,
              (SELECT COUNT(*) FROM topic_completions tc JOIN topics t ON t.id=tc.topic_id JOIN enrollments en ON en.student_id=tc.student_id AND en.class_id=s.class_id JOIN users u ON u.id=tc.student_id WHERE t.subject_id=s.id AND u.role IN ('student','student_self','student_school') AND u.is_active=TRUE) completions
            FROM subjects s WHERE s.teacher_id=? ORDER BY s.name,s.id LIMIT 100
            """,(rs,n)->new SubjectInfo(rs.getLong("id"),rs.getString("name"),rs.getObject("class_id")==null?null:rs.getLong("learners"),rs.getInt("topics"),rs.getLong("completions")),teacherId);
        Totals overall=new Totals(); Map<Long,Totals> bySubject=new HashMap<>(); List<Result> recent=new ArrayList<>();
        subjects.forEach(s->bySubject.put(s.id(),new Totals()));
        long[] bands = new long[4];
        long[] elapsed = new long[1];
        Map<LearnerKey,LearnerScores> learnerScores = new HashMap<>();
        LocalDateTime now = LocalDateTime.now(java.time.ZoneOffset.UTC);
        String attemptsSql="SELECT a.id,a.student_id,a.status,a.score,a.review_json,a.completed_at,a.deadline_at,e.id exam_id,e.title,e.subject_id,s.class_id,s.name subject_name,c.name class_name,u.full_name "+ATTEMPT_SCOPE+" ORDER BY COALESCE(a.completed_at,a.started_at) DESC,a.id DESC";
        jdbc.query(connection->{PreparedStatement statement=connection.prepareStatement(attemptsSql); statement.setLong(1,teacherId);statement.setLong(2,teacherId);statement.setFetchSize(200);return statement;},(RowCallbackHandler)rs->{
            String status=rs.getString("status"); long student=rs.getLong("student_id"); Long subjectId=rs.getObject("subject_id",Long.class);
            Score score=score(status,rs.getObject("score",Integer.class),rs.getString("review_json"));
            overall.accept(student,status,score.percentage());
            // The new insights intentionally exclude standalone/self-study records, even if a teacher owns an exam.
            if(rs.getObject("class_id")!=null && subjectId!=null) {
                if(score.percentage()!=null) {
                    double pct=score.percentage();
                    bands[pct<40?0:pct<60?1:pct<80?2:3]++;
                    LearnerKey key=new LearnerKey(student,subjectId);
                    LearnerScores learner=learnerScores.get(key);
                    // Result stream is newest completed first; a legacy unknown score does not establish mastery.
                    if(learner==null) {
                        learner=new LearnerScores(rs.getString("full_name"),rs.getString("subject_name"),rs.getString("class_name"),pct);
                        learnerScores.put(key,learner);
                    }
                    learner.accept(pct);
                } else if("in_progress".equals(status)) {
                    LocalDateTime deadline=time(rs,"deadline_at");
                    if(deadline!=null && !deadline.isAfter(now)) elapsed[0]++;
                }
            }
            if(subjectId!=null && bySubject.containsKey(subjectId)) bySubject.get(subjectId).accept(student,status,score.percentage());
            if(recent.size()<RECENT_LIMIT && ("completed".equals(status)||"terminated".equals(status)||"expired".equals(status))) recent.add(new Result(rs.getLong("id"),rs.getLong("exam_id"),subjectId,rs.getString("full_name"),rs.getString("subject_name"),rs.getString("title"),score.score(),score.marks(),score.percentage(),status,time(rs,"completed_at")));
        });
        String focusSql="SELECT pl.id,pl.exam_attempt_id,pl.logged_at,e.title,u.full_name FROM proctoring_logs pl JOIN exam_attempts a ON a.id=pl.exam_attempt_id JOIN exams e ON e.id=a.exam_id LEFT JOIN subjects s ON s.id=e.subject_id JOIN users u ON u.id=a.student_id WHERE "+EXAM_SCOPE+" AND "+STUDENT+" AND pl.student_id=a.student_id AND e.is_proctored=TRUE AND pl.violation_type IN ('browser_event','tab_switch','window_blur','page_hidden') AND (s.class_id IS NULL OR EXISTS (SELECT 1 FROM enrollments en WHERE en.student_id=a.student_id AND en.class_id=s.class_id)) ORDER BY pl.logged_at DESC,pl.id DESC LIMIT 20";
        List<MonitoringEvent> events=jdbc.query(focusSql,(rs,n)->new MonitoringEvent(rs.getLong("id"),rs.getLong("exam_attempt_id"),rs.getString("title"),rs.getString("full_name"),"Reported browser focus or tab event",time(rs,"logged_at")),teacherId,teacherId);
        List<SubjectStats> subjectStats=subjects.stream().map(s->{Totals t=bySubject.get(s.id()); Double completion=s.assignedStudents()==null || s.assignedStudents()==0 || s.topics()==0?null:round(100.0*s.completions()/((double)s.topics()*s.assignedStudents())); return new SubjectStats(s.id(),s.name(),t.submissions,t.scored,t.students.size(),t.average(),t.passRate(),s.assignedStudents(),completion,s.topics(),s.completions());}).toList();
        List<ScoreBand> distribution=List.of(new ScoreBand("Below 40%",bands[0]),new ScoreBand("40–<60%",bands[1]),new ScoreBand("60–<80%",bands[2]),new ScoreBand("80–100%",bands[3]));
        List<LearnerFollowUp> followUps=learnerScores.entrySet().stream().filter(entry->entry.getValue().latest<40)
                .sorted(Comparator.comparingDouble((Map.Entry<LearnerKey,LearnerScores> entry)->entry.getValue().latest)
                        .thenComparingLong(entry->entry.getKey().studentId()).thenComparingLong(entry->entry.getKey().subjectId()))
                .limit(10).map(entry->entry.getValue().response()).toList();
        List<TopicCoverage> coverageGaps=jdbc.query("""
            SELECT t.id,t.title,s.name subject_name,c.name class_name,COUNT(tc.id) completed,COUNT(*) learners
            FROM topics t JOIN subjects s ON s.id=t.subject_id JOIN classes c ON c.id=s.class_id
            JOIN enrollments en ON en.class_id=c.id JOIN users u ON u.id=en.student_id
            LEFT JOIN topic_completions tc ON tc.topic_id=t.id AND tc.student_id=en.student_id
            WHERE s.teacher_id=? AND u.role IN ('student','student_self','student_school') AND u.is_active=TRUE
            GROUP BY t.id,t.title,s.name,c.name HAVING COUNT(tc.id)<COUNT(*)
            ORDER BY COUNT(tc.id)*1.0/COUNT(*) ASC,t.id ASC LIMIT 12
            """,(rs,n)->new TopicCoverage(rs.getLong("id"),rs.getString("title"),rs.getString("subject_name"),rs.getString("class_name"),rs.getLong("completed"),rs.getLong("learners"),round(100.0*rs.getLong("completed")/rs.getLong("learners"))),teacherId);
        List<ScheduledExamCoverage> scheduled=jdbc.query("""
            SELECT * FROM (
              SELECT e.id,e.title,s.name subject_name,c.name class_name,e.scheduled_at,e.status,COUNT(*) learners,
                  SUM(CASE WHEN EXISTS (SELECT 1 FROM exam_attempts a WHERE a.exam_id=e.id AND a.student_id=en.student_id) THEN 1 ELSE 0 END) started,
                  SUM(CASE WHEN EXISTS (SELECT 1 FROM exam_attempts a WHERE a.exam_id=e.id AND a.student_id=en.student_id AND a.status='completed') THEN 1 ELSE 0 END) completed
              FROM exams e JOIN subjects s ON s.id=e.subject_id JOIN classes c ON c.id=s.class_id
              JOIN enrollments en ON en.class_id=c.id JOIN users u ON u.id=en.student_id
              WHERE e.created_by=? AND s.teacher_id=? AND e.status IN ('active','scheduled','completed') AND e.scheduled_at IS NOT NULL AND e.scheduled_at<=?
                AND u.role IN ('student','student_self','student_school') AND u.is_active=TRUE
              GROUP BY e.id,e.title,s.name,c.name,e.scheduled_at,e.status
            ) coverage WHERE completed<learners ORDER BY scheduled_at DESC,id DESC LIMIT 12
            """,(rs,n)->new ScheduledExamCoverage(rs.getLong("id"),rs.getString("title"),rs.getString("subject_name"),rs.getString("class_name"),time(rs,"scheduled_at"),rs.getString("status"),rs.getLong("learners"),rs.getLong("started"),rs.getLong("completed")),teacherId,teacherId,now);
        Insights insights=new Insights(Arrays.stream(bands).sum(),distribution,coverageGaps,followUps,scheduled,elapsed[0]);
        return new Analytics(new Summary(overall.submissions,overall.scored,overall.average(),overall.passRate(),overall.students.size(),assignedStudents,assignedSubjects,exams.total(),exams.active(),exams.subjects(),overall.attempts,overall.inProgress,overall.terminated,overall.expired),subjectStats,recent,events,insights);
    }

    private long count(String sql,Long id){Long result=jdbc.queryForObject(sql,Long.class,id);return result==null?0:result;}
    private static LocalDateTime time(ResultSet rs,String column)throws SQLException {Timestamp t=rs.getTimestamp(column);return t==null?null:t.toLocalDateTime();}
    private static double round(double x){return Math.round(100*x)/100.0;}
    private Score score(String status,Integer score,String review){
        if(!"completed".equals(status)||score==null||review==null)return new Score(null,null,null);
        try { var json=mapper.readTree(review); if(!json.isArray()) return new Score(null,null,null); long marks=0; for(var row:json){var mark=row.get("marks");if(mark==null||!mark.isIntegralNumber()||!mark.canConvertToInt()||mark.asInt()<0)return new Score(null,null,null);marks+=mark.asInt();} if(marks<=0||marks>Integer.MAX_VALUE||score<0||score>marks)return new Score(null,null,null);return new Score(score,(int)marks,round(score*100.0/marks)); }
        catch(Exception malformed){return new Score(null,null,null);}
    }
}
