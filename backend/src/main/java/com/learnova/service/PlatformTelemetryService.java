package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class PlatformTelemetryService {
    private final JdbcTemplate jdbc;
    private final GeminiApiConfig gemini;
    private final AtomicLong lastCleanup = new AtomicLong();
    private static final String AI = "category IN ('AI notes','AI assistant','Practice questions','AI doubt solver')";
    public PlatformTelemetryService(JdbcTemplate jdbc, GeminiApiConfig gemini) {
        this.jdbc = jdbc;
        this.gemini = gemini;
    }

    public void record(String category, String method, String role, int status, long elapsed) {
        jdbc.update("INSERT INTO platform_activity (category,request_method,actor_role,http_status,duration_ms,created_at) VALUES (?,?,?,?,?,?)",
                category, method, role, status, elapsed, LocalDateTime.now(ZoneOffset.UTC));
        long now = System.currentTimeMillis();
        long last = lastCleanup.get();
        if (now - last > Duration.ofHours(24).toMillis() && lastCleanup.compareAndSet(last, now)) {
            jdbc.update("DELETE FROM platform_activity WHERE created_at < ?", LocalDateTime.now(ZoneOffset.UTC).minusDays(30));
        }
    }

    public Map<String, Object> health() {
        boolean database = false;
        Long databaseMs = null;
        long start = System.nanoTime();
        try {
            database = Integer.valueOf(1).equals(jdbc.queryForObject("SELECT 1", Integer.class));
            databaseMs = (System.nanoTime() - start) / 1_000_000;
        } catch (RuntimeException ignored) {
            // Do not expose connection details.
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("database", database);
        result.put("databaseMs", databaseMs);
        result.put("aiConfigured", gemini.getApiKey() != null && !gemini.getApiKey().isBlank());
        result.put("model", gemini.getModel());
        result.put("checkedAt", Instant.now());
        return result;
    }

    private long count(String sql, Object... args) {
        Long value = jdbc.queryForObject(sql, Long.class, args);
        return value == null ? 0 : value;
    }

    public Map<String, Object> overview() {
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDateTime from = today.minusDays(6).atStartOfDay();
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            LocalDateTime start = day.atStartOfDay();
            LocalDateTime end = day.plusDays(1).atStartOfDay();
            trend.add(Map.of("day", day.toString(),
                    "events", count("SELECT COUNT(*) FROM platform_activity WHERE created_at >= ? AND created_at < ?", start, end),
                    "ai", count("SELECT COUNT(*) FROM platform_activity WHERE " + AI + " AND created_at >= ? AND created_at < ?", start, end)));
        }
        Map<String, Long> aiBreakdown = new LinkedHashMap<>();
        for (String category : List.of("AI notes", "AI assistant", "Practice questions", "AI doubt solver")) {
            aiBreakdown.put(category, count("SELECT COUNT(*) FROM platform_activity WHERE category = ? AND created_at >= ?", category, from));
        }
        List<Map<String, Object>> recent = jdbc.query("SELECT id,category,request_method,actor_role,http_status,duration_ms,created_at FROM platform_activity WHERE created_at >= ? ORDER BY created_at DESC,id DESC LIMIT 100", (rs, row) ->
                Map.of("id", rs.getLong("id"), "category", rs.getString("category"), "method", rs.getString("request_method"),
                        "role", rs.getString("actor_role"), "status", rs.getInt("http_status"), "durationMs", rs.getLong("duration_ms"),
                        "timestamp", rs.getTimestamp("created_at").toLocalDateTime().toInstant(ZoneOffset.UTC)), LocalDateTime.now(ZoneOffset.UTC).minusDays(30));
        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("users", count("SELECT COUNT(*) FROM users"));
        counts.put("activeUsers", count("SELECT COUNT(*) FROM users WHERE is_active = TRUE"));
        for (String role : List.of("student", "teacher", "admin")) {
            String aliases = switch (role) {
                case "student" -> "('student','student_self','student_school')";
                case "admin" -> "('admin','platform_admin','school_admin')";
                default -> "('teacher')";
            };
            counts.put(role, count("SELECT COUNT(*) FROM users WHERE LOWER(role) IN " + aliases));
        }
        counts.put("subjects", count("SELECT COUNT(*) FROM subjects"));
        counts.put("exams", count("SELECT COUNT(*) FROM exams"));
        counts.put("activeExams", count("SELECT COUNT(*) FROM exams WHERE LOWER(status) = 'active'"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("counts", counts);
        result.put("trend", trend);
        result.put("aiRequests", aiBreakdown.values().stream().mapToLong(Long::longValue).sum());
        result.put("aiBreakdown", aiBreakdown);
        result.put("averageAiMs", jdbc.queryForObject("SELECT AVG(duration_ms) FROM platform_activity WHERE " + AI + " AND created_at >= ?", Double.class, from));
        result.put("recentEvents", recent);
        result.put("health", health());
        return result;
    }
}
