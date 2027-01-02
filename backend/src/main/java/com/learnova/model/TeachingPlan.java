package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "teaching_plans")
public class TeachingPlan {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;
    @Column(name = "class_id", nullable = false)
    private Long classId;
    @Column(name = "topic_id")
    private Long topicId;
    @Column(name = "planned_date", nullable = false)
    private LocalDate plannedDate;
    @Column(nullable = false, length = 180)
    private String title;
    @Column(nullable = false, length = 4000)
    private String notes = "";
    @Column(nullable = false, length = 16)
    private String status = "planned";
    @Version
    private Long version;

    public Long getId() { return id; }
    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }
    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }
    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }
    public LocalDate getPlannedDate() { return plannedDate; }
    public void setPlannedDate(LocalDate plannedDate) { this.plannedDate = plannedDate; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
}
