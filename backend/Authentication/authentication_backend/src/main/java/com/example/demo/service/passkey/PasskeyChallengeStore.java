package com.example.demo.service.passkey;

import com.example.demo.exception.AppException.TooManyAttemptsException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Kho challenge WebAuthn: song ngan, dung mot lan.
 *
 * <p>Moi lan xin options, server luu yeu cau (challenge nam trong do) duoi mot
 * {@code requestId} ngau nhien 256 bit va tra requestId cho app. Khi app gui
 * ket qua, {@link #take} **xoa** muc nay truoc khi kiem tra, nen mot
 * challenge khong bao gio dung duoc hai lan (chong replay), ke ca khi lan dau
 * that bai.
 *
 * <p>Luu trong bo nho cua tien trinh: dung cho mot instance (VPS hien tai).
 * Khi chay nhieu instance phai doi sang kho dung chung (Redis / bang DB), neu
 * khong options cap o instance nay se khong tim thay o instance kia.
 * Khoi dong lai server lam mat cac challenge dang cho: nguoi dung chi can
 * thu lai.
 */
@Component
public class PasskeyChallengeStore {

    public enum Kind {
        REGISTRATION,
        AUTHENTICATION
    }

    /** Tran so luong de ke tan cong khong lam day bo nho bang cach xin options lien tuc. */
    static final int MAX_ENTRIES = 10_000;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final Duration ttl;
    private final Clock clock;
    private final Map<String, Entry> entries = new ConcurrentHashMap<>();

    @Autowired
    public PasskeyChallengeStore(
            @Value("${app.passkey.challenge-ttl:PT5M}") Duration ttl
    ) {
        this(ttl, Clock.systemUTC());
    }

    PasskeyChallengeStore(Duration ttl, Clock clock) {
        if (ttl.isZero() || ttl.isNegative()) {
            throw new IllegalArgumentException("Passkey challenge TTL must be positive");
        }
        this.ttl = ttl;
        this.clock = clock;
    }

    /**
     * Luu mot yeu cau dang cho va tra ve requestId.
     *
     * @param userId nguoi dung so huu yeu cau (dang ky), hoac null (dang nhap)
     */
    public String put(Kind kind, Long userId, Object request) {

        if (entries.size() >= MAX_ENTRIES) {
            prune();
            if (entries.size() >= MAX_ENTRIES) {
                throw new TooManyAttemptsException(
                        "Hệ thống đang bận. Vui lòng thử lại sau ít phút"
                );
            }
        }

        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String requestId = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);

        entries.put(requestId, new Entry(
                kind,
                userId,
                request,
                clock.instant().plus(ttl)
        ));

        return requestId;
    }

    /**
     * Lay va xoa yeu cau. Rong khi: khong ton tai, da dung, het han, sai loai
     * hoac thuoc nguoi dung khac.
     */
    public <T> Optional<T> take(
            String requestId,
            Kind kind,
            Long userId,
            Class<T> type
    ) {

        if (requestId == null || requestId.isBlank()) {
            return Optional.empty();
        }

        // remove truoc, kiem tra sau: dam bao dung mot lan.
        Entry entry = entries.remove(requestId);

        if (entry == null
                || !clock.instant().isBefore(entry.expiresAt)
                || entry.kind != kind
                || !Objects.equals(entry.userId, userId)
                || !type.isInstance(entry.request)) {
            return Optional.empty();
        }

        return Optional.of(type.cast(entry.request));
    }

    /** So muc dang giu (da loai muc het han). Dung cho test. */
    int size() {
        prune();
        return entries.size();
    }

    private void prune() {
        Instant now = clock.instant();
        entries.entrySet().removeIf(e -> !now.isBefore(e.getValue().expiresAt));
    }

    private record Entry(
            Kind kind,
            Long userId,
            Object request,
            Instant expiresAt
    ) {
    }
}
