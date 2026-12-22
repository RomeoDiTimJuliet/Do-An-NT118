package com.example.demo.security;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RecoveryRateLimiterTest {
    @Test
    void forgotIsLimitedByIpAndPhoneSeparately() {
        MutableClock clock = new MutableClock();
        RecoveryRateLimiter limiter = new RecoveryRateLimiter(
                Duration.ofMinutes(15), 2, 2, 3, 3, clock);

        assertDoesNotThrow(() -> limiter.checkForgot("10.0.0.1", "0901234567"));
        assertDoesNotThrow(() -> limiter.checkForgot("10.0.0.1", "0901234567"));
        assertThrows(TooManyAttemptsException.class,
                () -> limiter.checkForgot("10.0.0.1", "0901234567"));
        assertThrows(TooManyAttemptsException.class,
                () -> limiter.checkForgot("10.0.0.2", "0901234567"));
    }

    @Test
    void resetUsesIndependentLimitsAndExpiresTheWindow() {
        MutableClock clock = new MutableClock();
        RecoveryRateLimiter limiter = new RecoveryRateLimiter(
                Duration.ofMinutes(1), 5, 5, 2, 2, clock);

        limiter.checkReset("10.0.0.1", "0901234567");
        limiter.checkReset("10.0.0.1", "0901234567");
        assertThrows(TooManyAttemptsException.class,
                () -> limiter.checkReset("10.0.0.1", "0901234567"));

        clock.advance(Duration.ofMinutes(1));
        assertDoesNotThrow(() -> limiter.checkReset("10.0.0.1", "0901234567"));
        assertEquals(2, limiter.counterCount());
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
