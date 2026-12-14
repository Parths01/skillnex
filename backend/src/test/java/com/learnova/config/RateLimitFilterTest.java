package com.learnova.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.springframework.web.filter.ForwardedHeaderFilter;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RateLimitFilterTest {

    @Test
    void forwardedHeaderCannotSplitRequestsAcrossRateLimitBuckets() throws Exception {
        RateLimitFilter filter = new RateLimitFilter(new ObjectMapper().findAndRegisterModules());
        FilterChain chain = (request, response) -> { };

        for (int requestNumber = 0; requestNumber < 60; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            request.setRequestURI("/api/test");
            request.setRemoteAddr("203.0.113.10");
            request.addHeader("X-Forwarded-For", "198.51.100." + requestNumber);
            filter.doFilter(request, new MockHttpServletResponse(), chain);
        }

        MockHttpServletRequest limitedRequest = new MockHttpServletRequest();
        limitedRequest.setRequestURI("/api/test");
        limitedRequest.setRemoteAddr("203.0.113.10");
        limitedRequest.addHeader("X-Forwarded-For", "192.0.2.1");
        MockHttpServletResponse limitedResponse = new MockHttpServletResponse();
        filter.doFilter(limitedRequest, limitedResponse, chain);

        assertEquals(429, limitedResponse.getStatus());
    }

    @Test
    void frameworkForwardedHeaderFilterProvidesRenderClientIpToRateLimiter() throws Exception {
        RateLimitFilter rateLimitFilter = new RateLimitFilter(new ObjectMapper().findAndRegisterModules());
        ForwardedHeaderFilter forwardedHeaderFilter = new ForwardedHeaderFilter();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
        request.setRemoteAddr("10.0.0.5");
        request.addHeader("X-Forwarded-For", "198.51.100.42");
        AtomicReference<String> observedRemoteAddress = new AtomicReference<>();

        forwardedHeaderFilter.doFilter(
                request,
                new MockHttpServletResponse(),
                (forwardedRequest, forwardedResponse) -> rateLimitFilter.doFilter(
                        forwardedRequest,
                        forwardedResponse,
                        (rateLimitedRequest, rateLimitedResponse) ->
                                observedRemoteAddress.set(
                                        ((jakarta.servlet.http.HttpServletRequest) rateLimitedRequest)
                                                .getRemoteAddr())));

        assertEquals("198.51.100.42", observedRemoteAddress.get());
    }

    @Test
    void evictsExpiredClientBuckets() throws Exception {
        MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
        RateLimitFilter filter = new RateLimitFilter(new ObjectMapper().findAndRegisterModules(), clock);
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setRequestURI("/api/test");
        request.setRemoteAddr("203.0.113.10");

        filter.doFilter(request, new MockHttpServletResponse(), emptyChain());
        assertEquals(0, filter.evictExpiredBuckets());

        clock.advanceSeconds(61);

        assertEquals(1, filter.evictExpiredBuckets());
    }

    private FilterChain emptyChain() {
        return (request, response) -> { };
    }

    private static class MutableClock extends Clock {
        private Instant current;

        private MutableClock(Instant current) {
            this.current = current;
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return current;
        }

        private void advanceSeconds(long seconds) {
            current = current.plusSeconds(seconds);
        }
    }
}
