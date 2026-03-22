package com.learnova.service;

import org.springframework.stereotype.Service;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ProgressService {
    private final Map<String, Map<String, Object>> progressStore = new ConcurrentHashMap<>();

    public List<Map<String, Object>> getStudentProgress(Long studentId) {
        List<Map<String, Object>> result = new ArrayList<>();
        progressStore.forEach((key, value) -> {
            if (key.startsWith(studentId.toString())) result.add(value);
        });
        return result;
    }

    public void updateProgress(Long studentId, Long subjectId, int topicsCompleted, int totalTopics) {
        String key = studentId + "_" + subjectId;
        Map<String, Object> entry = new HashMap<>();
        entry.put("studentId", studentId);
        entry.put("subjectId", subjectId);
        entry.put("topicsCompleted", topicsCompleted);
        entry.put("totalTopics", totalTopics);
        double pct = totalTopics > 0 ? (topicsCompleted * 100.0 / totalTopics) : 0;
        entry.put("completionPercentage", Math.round(pct * 100.0) / 100.0);
        progressStore.put(key, entry);
    }
}
