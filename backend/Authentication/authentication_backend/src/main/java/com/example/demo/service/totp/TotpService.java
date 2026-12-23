package com.example.demo.service.totp;

import com.example.demo.entity.User;
import com.example.demo.common.Base32;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Locale;

/**
 * TOTP - Time-based One-Time Password (RFC 6238) voi HMAC-SHA1.
 *
 * Tuong thich Google Authenticator, Microsoft Authenticator, Authy,
 * 1Password... Khong goi bat ky API ben ngoai nao: ma duoc tinh
 * hoan toan tren server tu secret + thoi gian hien tai.
 */
@Service
public class TotpService {

    public static final int DIGITS = 6;
    public static final int PERIOD_SECONDS = 30;
    public static final String ALGORITHM = "SHA1";

    /** So buoc thoi gian cho phep lech (truoc va sau) de bu dong ho lech gio. */
    public static final int DEFAULT_WINDOW_STEPS = 1;

    /** So lan nhap sai toi da truoc khi khoa tam thoi. */
    public static final int MAX_ATTEMPTS = 5;

    /** Thoi gian khoa sau khi nhap sai qua so lan cho phep. */
    public static final int LOCK_MINUTES = 15;

    private static final int SECRET_BYTES = 20;
    private static final int OTP_MODULO = 1_000_000;

    private final SecureRandom secureRandom = new SecureRandom();

    private final String issuer;
    private final int windowSteps;

    public TotpService(
            @Value("${app.totp.issuer:StudyY}") String issuer,
            @Value("${app.totp.window-steps:1}") int windowSteps
    ) {
        this.issuer = issuer;
        this.windowSteps = Math.max(0, windowSteps);
    }

    public String getIssuer() {
        return issuer;
    }

    /**
     * Sinh secret ngau nhien 160 bit, tra ve dang Base32 (32 ky tu).
     */
    public String generateSecret() {

        byte[] random = new byte[SECRET_BYTES];
        secureRandom.nextBytes(random);

        return Base32.encode(random);
    }

    /**
     * Tao URI chuan otpauth:// de app hien QR code.
     * Vi du:
     * otpauth://totp/StudyY:0912345678?secret=ABC...&issuer=StudyY
     */
    public String buildOtpAuthUri(String accountName, String secret) {

        String label = urlEncode(issuer) + ":" + urlEncode(accountName);

        return "otpauth://totp/" + label
                + "?secret=" + secret
                + "&issuer=" + urlEncode(issuer)
                + "&algorithm=" + ALGORITHM
                + "&digits=" + DIGITS
                + "&period=" + PERIOD_SECONDS;
    }

    public long currentTimeStep() {
        return Instant.now().getEpochSecond() / PERIOD_SECONDS;
    }

    /**
     * Sinh ma 6 so cho mot buoc thoi gian bat ky.
     * Can cho unit test va cho script smoke test.
     */
    public String generateCodeForStep(String secret, long timeStep) {
        return String.format(
                Locale.ROOT,
                "%0" + DIGITS + "d",
                generateCode(secret, timeStep)
        );
    }

    /**
     * Kiem tra ma nguoi dung nhap.
     *
     * @return buoc thoi gian khop (de chong replay), hoac null neu sai.
     */
    public Long verifyCode(String secret, String code) {

        if (secret == null || secret.isBlank() || code == null) {
            return null;
        }

        String normalized = code.replaceAll("\\s", "");

        if (!normalized.matches("\\d{" + DIGITS + "}")) {
            return null;
        }

        long currentStep = currentTimeStep();

        for (int offset = -windowSteps; offset <= windowSteps; offset++) {

            long step = currentStep + offset;

            if (step < 0) {
                continue;
            }

            String expected = String.format(
                    Locale.ROOT,
                    "%0" + DIGITS + "d",
                    generateCode(secret, step)
            );

            if (MessageDigest.isEqual(
                    expected.getBytes(StandardCharsets.UTF_8),
                    normalized.getBytes(StandardCharsets.UTF_8)
            )) {
                return step;
            }
        }

        return null;
    }

    /**
     * Tinh ma TOTP cho mot buoc thoi gian cu the.
     * Package-private de unit test doi chieu voi test vector RFC 6238.
     */
    int generateCode(String secret, long timeStep) {

        byte[] key = Base32.decode(secret);

        byte[] message = new byte[8];

        for (int i = 7; i >= 0; i--) {
            message[i] = (byte) (timeStep & 0xFF);
            timeStep >>= 8;
        }

        byte[] hash = hmacSha1(key, message);

        int offset = hash[hash.length - 1] & 0x0F;

        int binary =
                ((hash[offset] & 0x7F) << 24)
                        | ((hash[offset + 1] & 0xFF) << 16)
                        | ((hash[offset + 2] & 0xFF) << 8)
                        | (hash[offset + 3] & 0xFF);

        return binary % OTP_MODULO;
    }

    // ------------------------------------------------------------------
    // Chinh sach chong brute-force, dung chung cho confirm va reset
    // ------------------------------------------------------------------

    public boolean isLocked(User user) {

        OffsetDateTime lockedUntil = user.getTotpLockedUntil();

        return lockedUntil != null
                && OffsetDateTime.now(ZoneOffset.UTC).isBefore(lockedUntil);
    }

    /**
     * Ghi nhan mot lan nhap sai. Tu lan thu MAX_ATTEMPTS tro di se khoa
     * tai khoan trong LOCK_MINUTES phut.
     *
     * @return true neu tai khoan vua bi khoa.
     */
    public boolean recordFailure(User user) {

        int attempts = user.getTotpFailedAttempts() + 1;

        if (attempts >= MAX_ATTEMPTS) {

            user.setTotpFailedAttempts(MAX_ATTEMPTS);
            user.setTotpLockedUntil(
                    OffsetDateTime.now(ZoneOffset.UTC)
                            .plusMinutes(LOCK_MINUTES)
            );

            return true;
        }

        user.setTotpFailedAttempts(attempts);

        return false;
    }

    public void clearFailures(User user) {
        user.setTotpFailedAttempts(0);
        user.setTotpLockedUntil(null);
    }

    /**
     * Chống replay: mot ma chi duoc chap nhan mot lan, va khong
     * chap nhan buoc thoi gian cu hon buoc da dung thanh cong.
     */
    public boolean isReplay(User user, long step) {

        Long lastUsed = user.getTotpLastUsedStep();

        return lastUsed != null && step <= lastUsed;
    }

    public void markUsed(User user, long step) {

        Long lastUsed = user.getTotpLastUsedStep();

        if (lastUsed == null || step > lastUsed) {
            user.setTotpLastUsedStep(step);
        }
    }

    // ------------------------------------------------------------------

    private byte[] hmacSha1(byte[] key, byte[] message) {

        try {
            Mac mac = Mac.getInstance("HmacSHA1");
            mac.init(new SecretKeySpec(key, "HmacSHA1"));

            return mac.doFinal(message);

        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(
                    "Không thể khởi tạo HmacSHA1", ex
            );
        }
    }

    private String urlEncode(String value) {
        return java.net.URLEncoder
                .encode(value, StandardCharsets.UTF_8)
                .replace("+", "%20");
    }
}