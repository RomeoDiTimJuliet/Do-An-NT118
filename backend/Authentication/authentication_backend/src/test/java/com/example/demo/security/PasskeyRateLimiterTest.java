package com.example.demo.security;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PasskeyRateLimiterTest {

    @Test
    void loginIsLimitedPerIp() {
        PasskeyRateLimiter limiter = new PasskeyRateLimiter(
                Duration.ofMinutes(15), 2, 5, new MutableClock());

        assertDoesNotThrow(() -> limiter.checkLogin("10.0.0.1"));
        assertDoesNotThrow(() -> limiter.checkLogin("10.0.0.1"));
        assertThrows(TooManyAttemptsException.class, () -> limiter.checkLogin("10.0.0.1"));

        assertDoesNotThrow(() -> limiter.checkLogin("10.0.0.2"));
    }

    @Test
    void registerIsLimitedPerUserAndIndependentOfLogin() {
        PasskeyRateLimiter limiter = new PasskeyRateLimiter(
                Duration.ofMinutes(15), 1, 2, new MutableClock());

        limiter.checkRegister(1L);
        limiter.checkRegister(1L);
        assertThrows(TooManyAttemptsException.class, () -> limiter.checkRegister(1L));

        assertDoesNotThrow(() -> limiter.checkRegister(2L));
        assertDoesNotThrow(() -> limiter.checkLogin("10.0.0.1"));
    }

    @Test
    void windowExpiresAndCountsReset() {
        MutableClock clock = new MutableClock();
        PasskeyRateLimiter limiter = new PasskeyRateLimiter(
                Duration.ofMinutes(1), 1, 1, clock);

        limiter.checkLogin("10.0.0.1");
        assertThrows(TooManyAttemptsException.class, () -> limiter.checkLogin("10.0.0.1"));

        clock.advance(Duration.ofMinutes(1));
        assertDoesNotThrow(() -> limiter.checkLogin("10.0.0.1"));
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThrows(IllegalArgumentException.class, () ->
                new PasskeyRateLimiter(Duration.ZERO, 1, 1, new MutableClock()));
        assertThrows(IllegalArgumentException.class, () ->
                new PasskeyRateLimiter(Duration.ofMinutes(1), 0, 1, new MutableClock()));
    }

    private static final class MutableClock extends Clock {
        private Instant now = Instant.parse("2026-01-01T00:00:00Z");

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
