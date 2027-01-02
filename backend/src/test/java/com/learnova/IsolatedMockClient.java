package com.learnova;

import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

/** A distinct mock client per JUnit test instance; never changes the actual API rate limiter. */
final class IsolatedMockClient {
    private static final AtomicInteger NEXT = new AtomicInteger();
    private IsolatedMockClient() {}

    static RequestPostProcessor address() {
        int id = NEXT.incrementAndGet();
        // RFC 2544 benchmarking network, distinct from MockMvc's shared default localhost.
        String ip = "198.18." + ((id >>> 8) & 255) + "." + (id & 255);
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }
}
