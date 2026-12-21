package com.example.demo.admin;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import com.example.demo.service.JwtService;

import com.example.demo.admin.AdminDTO.AdminLoginRequest;
import com.example.demo.admin.AdminDTO.AdminLoginResponse;
import com.example.demo.admin.AdminDTO.AdminProfileResponse;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Dang nhap cho trang quan tri.
 *
 * Khac voi nguoi dung thuong, quan tri vien khong co ban ghi trong
 * bang users. Tai khoan quan tri lay tu bien moi truong:
 *   ADMIN_USERNAME / ADMIN_PASSWORD
 *
 * ADMIN_PASSWORD chap nhan 2 dang:
 *   - chuoi tho (so sanh constant-time)
 *   - hash BCrypt bat dau bang "$2" (khuyen nghi tren production)
 *
 * Chong brute-force: toi da 5 lan sai / 5 phut cho moi cap
 * (ten dang nhap + IP). Dem theo IP de ke tan cong khong the khoa
 * tai khoan that tu mot may khac.
 */
@Service
public class AdminAuthService {

    private static final int MAX_ATTEMPTS = 5;
    private static final Duration ATTEMPT_WINDOW = Duration.ofMinutes(5);

    private final JwtService jwtService;
    private final BCryptPasswordEncoder passwordEncoder =
            new BCryptPasswordEncoder();

    private final String adminUsername;
    private final String adminPassword;

    /** key = "username|ip" */
    private final Map<String, Attempt> attempts = new ConcurrentHashMap<>();

    public AdminAuthService(
            JwtService jwtService,
            @Value("${app.admin.username:}") String adminUsername,
            @Value("${app.admin.password:}") String adminPassword
    ) {
        this.jwtService = jwtService;
        this.adminUsername = adminUsername == null ? "" : adminUsername.trim();
        this.adminPassword = adminPassword == null ? "" : adminPassword.trim();
    }

    public boolean isConfigured() {
        return !adminUsername.isEmpty() && !adminPassword.isEmpty();
    }

    public AdminLoginResponse login(
            AdminLoginRequest request,
            String clientIp
    ) {

        if (!isConfigured()) {
            throw new AppException(ErrorCode.ADMIN_NOT_CONFIGURED,
                    "Chưa cấu hình tài khoản quản trị trên máy chủ"
            );
        }

        pruneExpiredAttempts();

        String username = request.username().trim();
        String key = username.toLowerCase() + "|" + safeIp(clientIp);

        Attempt attempt = attempts.get(key);

        if (attempt != null && attempt.lockedUntil != null
                && attempt.lockedUntil.isAfter(Instant.now())) {
            throw new TooManyAttemptsException(
                    "Bạn đã nhập sai quá nhiều lần. Vui lòng thử lại sau vài phút."
            );
        }

        boolean usernameMatches = constantTimeEquals(
                adminUsername, username
        );
        boolean passwordMatches = verifyPassword(request.password());

        if (!usernameMatches || !passwordMatches) {
            registerFailure(key);
            throw new AppException(ErrorCode.INVALID_CREDENTIALS,
                    "Tên đăng nhập hoặc mật khẩu không chính xác"
            );
        }

        attempts.remove(key);

        String token = jwtService.generateAdminToken(adminUsername);

        return new AdminLoginResponse(
                adminUsername,
                token,
                "Bearer",
                JwtService.ADMIN_TOKEN_HOURS * 3600
        );
    }

    public AdminProfileResponse profile(String username) {
        return new AdminProfileResponse(
                username,
                "ROLE_ADMIN",
                "Bearer"
        );
    }

    // ------------------------------------------------------------------

    private boolean verifyPassword(String rawPassword) {

        if (adminPassword.startsWith("$2")) {
            return passwordEncoder.matches(
                    rawPassword,
                    adminPassword
            );
        }

        return constantTimeEquals(adminPassword, rawPassword);
    }

    private void registerFailure(String key) {

        Instant now = Instant.now();

        attempts.compute(key, (k, current) -> {

            if (current == null
                    || current.windowStartedAt
                    .plus(ATTEMPT_WINDOW).isBefore(now)) {

                return new Attempt(now, 1, null);
            }

            int failures = current.failures + 1;

            if (failures >= MAX_ATTEMPTS) {
                return new Attempt(
                        now,
                        0,
                        now.plus(ATTEMPT_WINDOW)
                );
            }

            return new Attempt(
                    current.windowStartedAt,
                    failures,
                    null
            );
        });
    }

    private void pruneExpiredAttempts() {

        Instant now = Instant.now();

        Iterator<Map.Entry<String, Attempt>> iterator =
                attempts.entrySet().iterator();

        while (iterator.hasNext()) {
            Attempt attempt = iterator.next().getValue();

            boolean expired = attempt.windowStartedAt
                    .plus(ATTEMPT_WINDOW).isBefore(now);

            boolean lockExpired = attempt.lockedUntil == null
                    || attempt.lockedUntil.isBefore(now);

            if (expired && lockExpired) {
                iterator.remove();
            }
        }
    }

    private String safeIp(String clientIp) {
        return clientIp == null ? "unknown" : clientIp;
    }

    private boolean constantTimeEquals(String expected, String actual) {

        if (expected == null || actual == null) {
            return false;
        }

        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    private static final class Attempt {
        private final Instant windowStartedAt;
        private final int failures;
        private final Instant lockedUntil;

        private Attempt(
                Instant windowStartedAt,
                int failures,
                Instant lockedUntil
        ) {
            this.windowStartedAt = windowStartedAt;
            this.failures = failures;
            this.lockedUntil = lockedUntil;
        }
    }
}
