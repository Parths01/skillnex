package com.learnova.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.flyway.autoconfigure.FlywayAutoConfiguration;
import org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration;
import org.springframework.boot.hibernate.autoconfigure.HibernateJpaAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.annotation.Import;

import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JwtProdProfileStartupTest {

    @Test
    void productionProfileRefusesToStartWithoutJwtSecret() {
        RuntimeException failure = startupFailure();

        assertTrue(rootCause(failure).getMessage().contains("Could not resolve placeholder 'JWT_SECRET'"));
    }

    @Test
    void productionProfileRefusesToStartWithShortJwtSecret() {
        RuntimeException failure = startupFailure("JWT_SECRET=short");

        assertTrue(rootCause(failure).getMessage().contains("jwt.secret must be at least 32 bytes"));
    }

    private RuntimeException startupFailure(String... properties) {
        String[] profileArguments = Stream.concat(
                Stream.of("--spring.profiles.active=prod"),
                Arrays.stream(properties).map(property -> "--" + property)
        ).toArray(String[]::new);
        String[] arguments = Stream.concat(
                Arrays.stream(profileArguments),
                Stream.of("--logging.config=classpath:logback-startup-test.xml")
        ).toArray(String[]::new);

        return assertThrows(RuntimeException.class, () -> {
            try (var ignored = new SpringApplicationBuilder(JwtTestApplication.class)
                    .web(WebApplicationType.NONE)
                    .properties("spring.main.banner-mode=off")
                    .run(arguments)) {
                throw new AssertionError("Production context should reject an invalid JWT secret");
            }
        });
    }

    private Throwable rootCause(Throwable failure) {
        Throwable cause = failure;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause;
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration(exclude = {
            DataSourceAutoConfiguration.class,
            HibernateJpaAutoConfiguration.class,
            FlywayAutoConfiguration.class
    })
    @Import(JwtUtil.class)
    static class JwtTestApplication {
    }
}
