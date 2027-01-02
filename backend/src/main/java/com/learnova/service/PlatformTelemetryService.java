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
        String key = gemini.getApiKey();
        result.put("aiConfigured", key != null && !key.isBlank() && !"your-gemini-api-key".equals(key));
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
        LocalDateTime until = today.plusDays(1).atStartOfDay();
        // One daily rollup rather than fourteen separate requests to the database.
        Map<LocalDate, Map<String, Object>> recordedDays = new HashMap<>();
        jdbc.query("SELECT CAST(created_at AS DATE) AS activity_day, COUNT(*) AS events, "
                        + "SUM(CASE WHEN " + AI + " THEN 1 ELSE 0 END) AS ai FROM platform_activity "
                        + "WHERE created_at >= ? AND created_at < ? GROUP BY CAST(created_at AS DATE)",
                rs -> {
                    LocalDate day = rs.getDate("activity_day").toLocalDate();
                    recordedDays.put(day, Map.of("day", day.toString(), "events", rs.getLong("events"), "ai", rs.getLong("ai")));
                }, from, until);
        List<Map<String, Object>> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            trend.add(recordedDays.getOrDefault(day, Map.of("day", day.toString(), "events", 0L, "ai", 0L)));
        }
        Map<String, Long> aiBreakdown = new LinkedHashMap<>();
        for (String category : List.of("AI notes", "AI assistant", "Practice questions", "AI doubt solver")) {
            aiBreakdown.put(category, 0L);
        }
        jdbc.query("SELECT category,COUNT(*) AS requests FROM platform_activity WHERE " + AI
                        + " AND created_at >= ? AND created_at < ? GROUP BY category",
                rs -> { aiBreakdown.put(rs.getString("category"), rs.getLong("requests")); }, from, until);
        Map<String, Object> outcomes = jdbc.queryForObject("SELECT "
                        + "COALESCE(SUM(CASE WHEN http_status >= 200 AND http_status < 300 THEN 1 ELSE 0 END),0) AS ok_count, "
                        + "COALESCE(SUM(CASE WHEN http_status >= 400 THEN 1 ELSE 0 END),0) AS error_count, "
                        + "AVG(duration_ms) AS average_ms FROM platform_activity WHERE " + AI
                        + " AND created_at >= ? AND created_at < ?",
                (rs, row) -> {
                    Map<String, Object> values = new LinkedHashMap<>();
                    values.put("successfulResponses", rs.getLong("ok_count"));
                    values.put("errorResponses", rs.getLong("error_count"));
                    double average = rs.getDouble("average_ms");
                    values.put("averageMs", rs.wasNull() ? null : average);
                    return values;
                }, from, until);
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
        counts.put("classes", count("SELECT COUNT(*) FROM classes"));
        counts.put("enrollments", count("SELECT COUNT(*) FROM enrollments"));
        counts.put("enrolledLearners", count("SELECT COUNT(DISTINCT e.student_id) FROM enrollments e "
                + "JOIN users u ON u.id = e.student_id WHERE u.is_active = TRUE "
                + "AND LOWER(u.role) IN ('student','student_self','student_school')"));
        counts.put("subjects", count("SELECT COUNT(*) FROM subjects"));
        counts.put("exams", count("SELECT COUNT(*) FROM exams"));
        counts.put("activeExams", count("SELECT COUNT(*) FROM exams WHERE LOWER(status) = 'active'"));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("counts", counts);
        result.put("trend", trend);
        result.put("aiRequests", aiBreakdown.values().stream().mapToLong(Long::longValue).sum());
        result.put("aiBreakdown", aiBreakdown);
        result.put("averageAiMs", outcomes.get("averageMs"));
        result.put("aiSuccessfulResponses", outcomes.get("successfulResponses"));
        result.put("aiErrorResponses", outcomes.get("errorResponses"));
        result.put("recentEvents", recent);
        result.put("health", health());
        return result;
    }
}
