package com.learnova.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.dto.ApiErrorResponse;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Simple in-memory rate limiter: 60 requests per minute per IP.
 * For high-traffic production, replace with Bucket4j + Redis/Caffeine.
 */
@Component
@Order(Ordered.LOWEST_PRECEDENCE)
public class RateLimitFilter implements Filter {

    private static final Logger log = LoggerFactory.getLogger(RateLimitFilter.class);
    private static final int MAX_REQUESTS_PER_MINUTE = 60;
    private static final long WINDOW_SECONDS = 60;

    private final Map<String, RateLimitEntry> requestCounts = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private volatile Instant lastCleanup = Instant.MIN;

    @Autowired
    public RateLimitFilter(ObjectMapper objectMapper) {
        this(objectMapper, Clock.systemUTC());
    }

    RateLimitFilter(ObjectMapper objectMapper, Clock clock) {
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {

        HttpServletRequest  request  = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        // Skip non-API paths
        String path = request.getRequestURI();
        if (!path.startsWith("/api/")) {
            chain.doFilter(req, res);
            return;
        }

        String ip = request.getRemoteAddr();
        cleanupExpiredBuckets();
        Instant now = clock.instant();
        RateLimitEntry entry = requestCounts.computeIfAbsent(ip, k -> new RateLimitEntry(now));

        if (entry.isRateLimited(now)) {
            log.warn("Rate limit exceeded for IP: {}", ip);
            response.setStatus(429);
            response.setContentType("application/json");
            objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                    Instant.now(), 429, "Too Many Requests", "Too many requests. Try again in 1 minute.",
                    path, Map.of()));
            return;
        }

        entry.increment(now);
        response.addHeader("X-RateLimit-Limit", String.valueOf(MAX_REQUESTS_PER_MINUTE));
        response.addHeader("X-RateLimit-Remaining", String.valueOf(entry.remaining()));
        chain.doFilter(req, res);
    }

    private void cleanupExpiredBuckets() {
        Instant now = clock.instant();
        if (now.isBefore(lastCleanup.plusSeconds(WINDOW_SECONDS))) {
            return;
        }
        evictExpiredBuckets(now);
        lastCleanup = now;
    }

    int evictExpiredBuckets() {
        return evictExpiredBuckets(clock.instant());
    }

    private int evictExpiredBuckets(Instant now) {
        AtomicInteger evicted = new AtomicInteger();
        requestCounts.entrySet().removeIf(entry -> {
            boolean expired = entry.getValue().isExpired(now);
            if (expired) {
                evicted.incrementAndGet();
            }
            return expired;
        });
        return evicted.get();
    }

    private static class RateLimitEntry {
        private final AtomicInteger count = new AtomicInteger(0);
        private volatile Instant windowStart;

        RateLimitEntry(Instant windowStart) {
            this.windowStart = windowStart;
        }

        void increment(Instant now) {
            resetIfExpired(now);
            count.incrementAndGet();
        }

        boolean isRateLimited(Instant now) {
            resetIfExpired(now);
            return count.get() >= MAX_REQUESTS_PER_MINUTE;
        }

        boolean isExpired(Instant now) {
            return !now.isBefore(windowStart.plusSeconds(WINDOW_SECONDS));
        }

        int remaining() {
            return Math.max(0, MAX_REQUESTS_PER_MINUTE - count.get());
        }

        private void resetIfExpired(Instant now) {
            if (isExpired(now)) {
                windowStart = now;
                count.set(0);
            }
        }
    }
}
