package com.example.demo.security;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Gioi han toc do cho cac endpoint ma khoa, cung kieu voi
 * {@link RecoveryRateLimiter}: dem trong bo nho theo cua so thoi gian co dinh.
 *
 * <ul>
 *   <li>Dang nhap (khong can token): gioi han theo IP. Moi lan dang nhap
 *       dung ton 2 luot (options + finish); mac dinh du cho vai chuc nguoi
 *       dung chung mot IP (wifi truong).</li>
 *   <li>Dang ky ma khoa (da dang nhap): gioi han theo nguoi dung.</li>
 * </ul>
 *
 * Khi chay nhieu instance can mot chinh sach dung chung (Redis / WAF).
 */
@Service
public final class PasskeyRateLimiter {

    private static final String MESSAGE =
            "Quá nhiều yêu cầu mã khóa. Vui lòng thử lại sau ít phút";

    private final int loginIpLimit;
    private final int registerUserLimit;
    private final Duration window;
    private final Clock clock;
    private final Map<String, Counter> counters = new ConcurrentHashMap<>();

    @Autowired
    public PasskeyRateLimiter(
            @Value("${app.passkey.rate-limit.window:PT15M}") Duration window,
            @Value("${app.passkey.rate-limit.login-ip-limit:60}") int loginIpLimit,
            @Value("${app.passkey.rate-limit.register-user-limit:20}") int registerUserLimit
    ) {
        this(window, loginIpLimit, registerUserLimit, Clock.systemUTC());
    }

    PasskeyRateLimiter(
            Duration window,
            int loginIpLimit,
            int registerUserLimit,
            Clock clock
    ) {
        if (window.isZero() || window.isNegative()) {
            throw new IllegalArgumentException("Passkey rate-limit window must be positive");
        }
        this.window = window;
        this.loginIpLimit = positive(loginIpLimit, "login IP limit");
        this.registerUserLimit = positive(registerUserLimit, "register user limit");
        this.clock = clock;
    }

    public void checkLogin(String ip) {
        check("login:ip:" + normalizeIp(ip), loginIpLimit);
    }

    public void checkRegister(Long userId) {
        check("register:user:" + userId, registerUserLimit);
    }

    /** Test hook: loai muc het han roi dem. */
    int counterCount() {
        prune();
        return counters.size();
    }

    private void check(String key, int limit) {
        Instant now = clock.instant();

        // Dam bao bo nho khong phinh to khi bi quet tu nhieu IP.
        if (counters.size() > 50_000) {
            prune();
        }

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

    private static int positive(int value, String label) {
        if (value <= 0) {
            throw new IllegalArgumentException(label + " must be positive");
        }
        return value;
    }

    private record Counter(Instant startedAt, int count) {
    }
}
