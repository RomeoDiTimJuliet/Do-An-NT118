package com.example.demo.service.totp;

import com.example.demo.entity.User;

import org.junit.jupiter.api.Test;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TotpServiceTest {

    /**
     * Secret ASCII "12345678901234567890" (RFC 6238, phu luc B)
     * duoi dang Base32.
     */
    private static final String RFC_SECRET =
            "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ";

    private final TotpService service =
            new TotpService("StudyY", 1);

    // ------------------------------------------------------------------
    // Doi chieu voi test vector RFC 6238 (HMAC-SHA1, 8 chu so).
    // Ma 6 chu so = 6 chu so cuoi cua gia tri 8 chu so.
    // ------------------------------------------------------------------

    @Test
    void matchesRfc6238TestVectors() {

        assertEquals(287082, service.generateCode(RFC_SECRET, 59L / 30L));
        assertEquals(81804, service.generateCode(RFC_SECRET, 1111111109L / 30L));
        assertEquals(5924, service.generateCode(RFC_SECRET, 1234567890L / 30L));
        assertEquals(279037, service.generateCode(RFC_SECRET, 2000000000L / 30L));
        assertEquals(353130, service.generateCode(RFC_SECRET, 20000000000L / 30L));
    }

    // ------------------------------------------------------------------
    // Sinh secret
    // ------------------------------------------------------------------

    @Test
    void generatesBase32SecretOf32Chars() {

        String secret = service.generateSecret();

        assertEquals(32, secret.length());
        assertTrue(secret.matches("[A-Z2-7]{32}"), secret);
    }

    @Test
    void generatesUniqueSecrets() {

        Set<String> secrets = new HashSet<>();

        for (int i = 0; i < 200; i++) {
            secrets.add(service.generateSecret());
        }

        assertEquals(200, secrets.size());
    }

    // ------------------------------------------------------------------
    // Otpauth URI
    // ------------------------------------------------------------------

    @Test
    void buildsOtpauthUriForGoogleAuthenticator() {

        String secret = service.generateSecret();

        String uri = service.buildOtpAuthUri("0912345678", secret);

        assertTrue(uri.startsWith("otpauth://totp/StudyY:0912345678?"));
        assertTrue(uri.contains("secret=" + secret));
        assertTrue(uri.contains("issuer=StudyY"));
        assertTrue(uri.contains("algorithm=SHA1"));
        assertTrue(uri.contains("digits=6"));
        assertTrue(uri.contains("period=30"));
    }

    // ------------------------------------------------------------------
    // Kiem tra ma
    // ------------------------------------------------------------------

    @Test
    void acceptsCurrentCode() {

        String secret = service.generateSecret();

        String code = currentCode(secret);

        assertNotNull(service.verifyCode(secret, code));
    }

    @Test
    void acceptsCodeFromPreviousStepBecauseOfWindow() {

        String secret = service.generateSecret();

        long previousStep = service.currentTimeStep() - 1;

        String code = String.format(
                Locale.ROOT,
                "%06d",
                service.generateCode(secret, previousStep)
        );

        assertEquals(
                previousStep,
                service.verifyCode(secret, code)
        );
    }

    @Test
    void rejectsReplayedStep() {

        String secret = service.generateSecret();

        String code = currentCode(secret);

        Long step = service.verifyCode(secret, code);

        assertNotNull(step);

        User user = new User();
        service.markUsed(user, step);

        assertTrue(service.isReplay(user, step));
        assertFalse(service.isReplay(user, step + 1));
    }

    @Test
    void rejectsMalformedCodes() {

        String secret = service.generateSecret();

        assertNull(service.verifyCode(secret, null));
        assertNull(service.verifyCode(secret, ""));
        assertNull(service.verifyCode(secret, "abcdef"));
        assertNull(service.verifyCode(secret, "12345"));
        assertNull(service.verifyCode(secret, "1234567"));
        assertNull(service.verifyCode(null, "123456"));
    }

    // ------------------------------------------------------------------
    // Chinh sach khoa
    // ------------------------------------------------------------------

    @Test
    void locksAfterFiveFailures() {

        User user = new User();

        for (int attempt = 1; attempt <= 4; attempt++) {
            assertFalse(service.recordFailure(user));
            assertFalse(service.isLocked(user));
        }

        assertTrue(service.recordFailure(user));
        assertTrue(service.isLocked(user));
        assertEquals(TotpService.MAX_ATTEMPTS, user.getTotpFailedAttempts());
        assertTrue(user.getTotpLockedUntil().isAfter(
                OffsetDateTime.now(ZoneOffset.UTC)
        ));
    }

    @Test
    void clearFailuresUnlocksAccount() {

        User user = new User();

        for (int i = 0; i < TotpService.MAX_ATTEMPTS; i++) {
            service.recordFailure(user);
        }

        assertTrue(service.isLocked(user));

        service.clearFailures(user);

        assertFalse(service.isLocked(user));
        assertEquals(0, user.getTotpFailedAttempts());
        assertNull(user.getTotpLockedUntil());
    }

    @Test
    void expiredLockIsNotTreatedAsLocked() {

        User user = new User();

        user.setTotpFailedAttempts(TotpService.MAX_ATTEMPTS);
        user.setTotpLockedUntil(
                OffsetDateTime.now(ZoneOffset.UTC).minusMinutes(1)
        );

        assertFalse(service.isLocked(user));
    }

    // ------------------------------------------------------------------

    private String currentCode(String secret) {

        return String.format(
                Locale.ROOT,
                "%06d",
                service.generateCode(secret, service.currentTimeStep())
        );
    }
}