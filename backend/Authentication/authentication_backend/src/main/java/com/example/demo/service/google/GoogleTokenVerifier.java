package com.example.demo.service.google;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwsHeader;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Jwk;
import io.jsonwebtoken.security.JwkSet;
import io.jsonwebtoken.security.Jwks;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/**
 * Xac minh Google ID token (luong Credential Manager - Flow A).
 *
 * Khong can client secret: app Android lay ID token tu Google, server
 * chi can kiem tra:
 *   1. chu ky RS256 bang bo khoa cong khai trong JWKS cua Google,
 *   2. issuer la Google,
 *   3. audience dung bang Web Client ID cua StudyY,
 *   4. token con han su dung.
 *
 * Ket qua la thong tin dinh danh da duoc Google bao dam.
 */
@Service
public class GoogleTokenVerifier {

    private static final Set<String> VALID_ISSUERS = Set.of(
            "accounts.google.com",
            "https://accounts.google.com"
    );

    /** Google khuyen nghi cache JWKS; 1 gio la du an toan. */
    private static final Duration JWKS_TTL = Duration.ofHours(1);

    private final String clientId;
    private final GoogleJwksProvider jwksProvider;

    private volatile Map<String, Key> cachedKeys = Map.of();
    private volatile Instant cachedAt = Instant.EPOCH;

    public GoogleTokenVerifier(
            @Value("${app.google.client-id:}") String clientId,
            GoogleJwksProvider jwksProvider
    ) {
        this.clientId = clientId == null ? "" : clientId.trim();
        this.jwksProvider = jwksProvider;
    }

    /**
     * Xac minh ID token va tra ve thong tin nguoi dung.
     *
     * @throws AppException if the Google client ID is missing or the token is invalid
     */
    public GoogleIdentity verify(String idToken) {

        if (clientId.isEmpty()) {
            throw new AppException(ErrorCode.GOOGLE_NOT_CONFIGURED,
                    "Máy chủ chưa cấu hình đăng nhập bằng Google"
            );
        }

        if (idToken == null || idToken.isBlank()) {
            throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                    "Thiếu mã đăng nhập Google"
            );
        }

        try {
            Claims claims = Jwts.parser()
                    .keyLocator(header -> resolveKey(header))
                    .build()
                    .parseSignedClaims(idToken.trim())
                    .getPayload();

            String issuer = claims.getIssuer();

            if (issuer == null || !VALID_ISSUERS.contains(issuer)) {
                throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        "Mã đăng nhập Google không hợp lệ"
                );
            }

            Set<String> audience = claims.getAudience();

            if (audience == null || !audience.contains(clientId)) {
                throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        "Mã đăng nhập Google không dành cho ứng dụng này"
                );
            }

            String subject = claims.getSubject();

            if (subject == null || subject.isBlank()) {
                throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        "Mã đăng nhập Google thiếu định danh người dùng"
                );
            }

            return new GoogleIdentity(
                    subject,
                    textClaim(claims, "email"),
                    booleanClaim(claims, "email_verified"),
                    textClaim(claims, "given_name"),
                    textClaim(claims, "family_name"),
                    textClaim(claims, "picture")
            );

        } catch (JwtException | IllegalArgumentException ex) {
            throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                    "Mã đăng nhập Google không hợp lệ hoặc đã hết hạn"
            );
        }
    }

    // ------------------------------------------------------------------

    private Key resolveKey(io.jsonwebtoken.Header header) {

        String keyId = header instanceof JwsHeader jwsHeader
                ? jwsHeader.getKeyId()
                : null;

        Key key = keys().get(keyId);

        if (key == null && keyId != null) {
            // Google xoay khoa dinh ky: tai lai mot lan roi thu lai.
            synchronized (this) {
                cachedAt = Instant.EPOCH;
                key = keys().get(keyId);
            }
        }

        if (key == null) {
            throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                    "Không tìm thấy khoá công khai của Google cho mã này"
            );
        }

        return key;
    }

    private Map<String, Key> keys() {

        Instant now = Instant.now();

        if (!cachedKeys.isEmpty()
                && Duration.between(cachedAt, now).compareTo(JWKS_TTL) < 0) {
            return cachedKeys;
        }

        synchronized (this) {

            now = Instant.now();

            if (!cachedKeys.isEmpty()
                    && Duration.between(cachedAt, now)
                            .compareTo(JWKS_TTL) < 0) {
                return cachedKeys;
            }

            Map<String, Key> parsed = parseJwks(
                    jwksProvider.fetchJwksJson()
            );

            if (parsed.isEmpty()) {
                throw new AppException(ErrorCode.INVALID_GOOGLE_TOKEN,
                        "Bộ khoá công khai của Google rỗng"
                );
            }

            cachedKeys = Map.copyOf(parsed);
            cachedAt = now;

            return cachedKeys;
        }
    }

    private static Map<String, Key> parseJwks(String json) {

        JwkSet set = Jwks.setParser()
                .build()
                .parse(json);

        Map<String, Key> keys = new HashMap<>();

        for (Jwk<?> jwk : set.getKeys()) {

            String id = jwk.getId();

            if (id != null && jwk.toKey() instanceof Key key) {
                keys.put(id, key);
            }
        }

        return keys;
    }

    private static String textClaim(Claims claims, String name) {

        Object value = claims.get(name);

        if (value instanceof String text && !text.isBlank()) {
            return text;
        }

        return null;
    }

    private static boolean booleanClaim(Claims claims, String name) {

        Object value = claims.get(name);

        if (value instanceof Boolean flag) {
            return flag;
        }

        if (value instanceof String text) {
            return Boolean.parseBoolean(text);
        }

        return false;
    }

    // ------------------------------------------------------------------

    /**
     * Thong tin dinh danh lay tu ID token da xac minh.
     */
    public record GoogleIdentity(
            String subject,
            String email,
            boolean emailVerified,
            String givenName,
            String familyName,
            String pictureUrl
    ) {
    }
}
