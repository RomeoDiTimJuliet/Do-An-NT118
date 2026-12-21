package com.example.demo.security;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-process abuse guard for the public password-recovery endpoints.
 *
 * <p>The client can only prevent accidental duplicate taps. This limiter is
 * deliberately keyed by both source IP and normalized phone number so a
 * caller cannot exhaust one account from a single address without also being
 * throttled at the network boundary. A shared Redis/WAF policy is still
 * required when the API runs on more than one instance.</p>
 */
@Service
public final class RecoveryRateLimiter {
    private static final String MESSAGE =
            "Quá nhiều yêu cầu khôi phục. Vui lòng thử lại sau ít phút";

    private final int forgotIpLimit;
    private final int forgotPhoneLimit;
    private final int resetIpLimit;
    private final int resetPhoneLimit;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    @Autowired
    public RecoveryRateLimiter(
            @Value("${app.recovery-rate-limit.window:PT15M}") Duration window,
            @Value("${app.recovery-rate-limit.forgot-ip-limit:10}") int forgotIpLimit,
            @Value("${app.recovery-rate-limit.forgot-phone-limit:5}") int forgotPhoneLimit,
            @Value("${app.recovery-rate-limit.reset-ip-limit:20}") int resetIpLimit,
            @Value("${app.recovery-rate-limit.reset-phone-limit:8}") int resetPhoneLimit
    ) {
        this(window, forgotIpLimit, forgotPhoneLimit, resetIpLimit, resetPhoneLimit,
                Clock.systemUTC());
    }

    RecoveryRateLimiter(
            Duration window,
            int forgotIpLimit,
            int forgotPhoneLimit,
            int resetIpLimit,
            int resetPhoneLimit,
            Clock clock
    ) {
        if (window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("Recovery rate-limit window must be positive");
        }
        this.window = window;
        this.forgotIpLimit = positive(forgotIpLimit, "forgot IP limit");
        this.forgotPhoneLimit = positive(forgotPhoneLimit, "forgot phone limit");
        this.resetIpLimit = positive(resetIpLimit, "reset IP limit");
        this.resetPhoneLimit = positive(resetPhoneLimit, "reset phone limit");
        this.clock = clock;
    }

    public void checkForgot(String ip, String phoneNumber) {
        check("forgot:ip:" + normalizeIp(ip), forgotIpLimit);
        check("forgot:phone:" + normalizePhone(phoneNumber), forgotPhoneLimit);
    }

    public void checkReset(String ip, String phoneNumber) {
        check("reset:ip:" + normalizeIp(ip), resetIpLimit);
        check("reset:phone:" + normalizePhone(phoneNumber), resetPhoneLimit);
    }

    /** Test/support hook for bounded cleanup; expired entries are also removed lazily. */
    int counterCount() {
        prune();
        return counters.size();
    }

    private void check(String key, int limit) {
        Instant now = clock.instant();
        counters.compute(key, (ignored, current) -> {
            if (current == null || !now.isBefore(current.startedAt.plus(window))) {
                return new Counter(now, 1);
            }
            if (current.count >= limit) {
                throw new TooManyAttemptsException(MESSAGE);
            }
            return new Counter(current.startedAt, current.count + 1);
        });
    }

    private void prune() {
        Instant now = clock.instant();
        counters.entrySet().removeIf(entry ->
                !now.isBefore(entry.getValue().startedAt.plus(window)));
    }

    private static String normalizeIp(String ip) {
        return ip == null || ip.isBlank() ? "unknown" : ip.trim();
    }

    private static String normalizePhone(String phoneNumber) {
        return phoneNumber == null ? "" : phoneNumber.trim();
    }

    private static int positive(int value, String label) {
        if (value <= 0) {
            throw new IllegalArgumentException(label + " must be positive");
        }
        return value;
    }

    private record Counter(Instant startedAt, int count) {
    }
}
