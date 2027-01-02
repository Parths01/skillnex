package com.learnova.config;

import com.learnova.service.PlatformTelemetryService;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.util.Set;
import org.slf4j.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.LOWEST_PRECEDENCE - 1)
public class PlatformActivityFilter extends OncePerRequestFilter {
    private static final Logger log = LoggerFactory.getLogger(PlatformActivityFilter.class);
    private final PlatformTelemetryService telemetry;
    public PlatformActivityFilter(PlatformTelemetryService telemetry) { this.telemetry = telemetry; }

    static String category(String method, String path) {
        if (!Set.of("POST","PUT","PATCH","DELETE").contains(method)) return null;
        if (path.equals("/api/auth/login")) return "Login";
        if (path.equals("/api/auth/register")) return "Registration";
        if (path.equals("/api/ai/notes/questions")) return "Practice questions";
        if (path.startsWith("/api/ai/notes/")) return "AI notes";
        if (path.startsWith("/api/ai/assistant/")) return "AI assistant";
        if (path.matches("/api/doubts/[^/]+/ai-solve")) return "AI doubt solver";
        if (path.equals("/api/material-publications") || path.startsWith("/api/material-publications/")) return "Material publications";
        if (path.equals("/api/assignments") || path.startsWith("/api/assignments/")) return "Assignments";
        if (path.equals("/api/class-announcements") || path.startsWith("/api/class-announcements/")) return "Class announcements";
        if (path.equals("/api/teacher/plans") || path.startsWith("/api/teacher/plans/")) return "Teaching plans";
        for (String resource : Set.of("users","classes","subjects","exams","questions","quizzes","progress","doubts","notifications","proctor")) {
            if (path.equals("/api/" + resource) || path.startsWith("/api/" + resource + "/")) {
                return resource.substring(0, 1).toUpperCase(java.util.Locale.ROOT) + resource.substring(1);
            }
        }
        return null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String category = category(request.getMethod(), request.getRequestURI().substring(request.getContextPath().length()));
        if (category == null) { chain.doFilter(request, response); return; }
        String role = "anonymous";
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null) {
            for (String candidate : Set.of("ADMIN", "TEACHER", "STUDENT")) {
                if (auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + candidate))) {
                    role = candidate.toLowerCase(java.util.Locale.ROOT);
                    break;
                }
            }
        }
        long start = System.nanoTime();
        int errorStatus = 0;
        try { chain.doFilter(request,response); }
        catch (ServletException | IOException | RuntimeException ex) { errorStatus = 500; throw ex; }
        finally {
            try {
                telemetry.record(category, request.getMethod(), role, errorStatus == 0 ? response.getStatus() : errorStatus,
                        (System.nanoTime() - start) / 1_000_000);
            } catch (RuntimeException e) { log.warn("Platform activity recording failed ({})", e.getClass().getSimpleName()); }
        }
    }
}
