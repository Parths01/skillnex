package com.learnova.service;

import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class ProgressService {

    // In a full impl, this would use a ProgressTrackingRepository.
    // For now, provides a simple in-memory stub that can be extended.
    private final Map<String, Map<String, Object>> progressStore = new HashMap<>();

    public List<Map<String, Object>> getStudentProgress(UUID studentId) {
        List<Map<String, Object>> result = new ArrayList<>();
        progressStore.forEach((key, value) -> {
            if (key.startsWith(studentId.toString())) {
                result.add(value);
            }
        });
        return result;
    }

    public void updateProgress(UUID studentId, UUID subjectId, int topicsCompleted, int totalTopics) {
        String key = studentId.toString() + "_" + subjectId.toString();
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
