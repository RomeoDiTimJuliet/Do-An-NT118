package com.example.demo.service.google;

import com.example.demo.exception.AppException;
import com.example.demo.exception.ErrorCode;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Jwks;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Kiem thu phan xac minh ID token cua Google.
 *
 * Sinh cap khoa RSA that, tu ky token giong het dinh dang Google phat
 * hanh, va gia lap JWKS bang chinh khoa cong khai do. Nho vay kiem tra
 * duoc ca chu ky, audience, issuer va han su dung ma khong can Internet.
 */
class GoogleTokenVerifierTest {

    private static final String CLIENT_ID =
            "130966022738-n4g0crjj8fpv6q45ul6fflk97up9po5o.apps.googleusercontent.com";

    private static final String KEY_ID = "test-key-1";

    private static KeyPair keyPair;
    private static String jwksJson;

    private GoogleTokenVerifier verifier;

    @BeforeEach
    void setUp() throws Exception {

        if (keyPair == null) {
            KeyPairGenerator generator =
                    KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            keyPair = generator.generateKeyPair();

            // Dung dung dinh dang JWKS ma Google tra ve:
            // {"keys":[{"kty":"RSA","kid":"...","n":"...","e":"...","alg":"RS256"}]}
            io.jsonwebtoken.security.RsaPublicJwk publicJwk =
                    Jwks.builder()
                            .key((java.security.interfaces.RSAPublicKey)
                                    keyPair.getPublic())
                            .id(KEY_ID)
                            .algorithm("RS256")
                            .build();

            jwksJson = "{\"keys\":[" + Jwks.json(publicJwk) + "]}";
        }

        GoogleJwksProvider provider = new GoogleJwksProvider(
                "https://www.googleapis.com/oauth2/v3/certs"
        ) {
            @Override
            public String fetchJwksJson() {
                return jwksJson;
            }
        };

        verifier = new GoogleTokenVerifier(CLIENT_ID, provider);
    }

    // ------------------------------------------------------------------

    @Test
    void acceptsTokenSignedByGoogleKey() {

        String token = token(
                "https://accounts.google.com",
                CLIENT_ID,
                "sub-123",
                new Date(System.currentTimeMillis() + 600_000)
        );

        GoogleTokenVerifier.GoogleIdentity identity = verifier.verify(token);

        assertEquals("sub-123", identity.subject());
        assertEquals("an.nguyen@gmail.com", identity.email());
        assertTrue(identity.emailVerified());
        assertEquals("An", identity.givenName());
        assertEquals("Nguyen", identity.familyName());
        assertEquals("https://example.com/a.png", identity.pictureUrl());
    }

    @Test
    void acceptsIssuerWithoutScheme() {

        String token = token(
                "accounts.google.com",
                CLIENT_ID,
                "sub-123",
                new Date(System.currentTimeMillis() + 600_000)
        );

        assertEquals("sub-123", verifier.verify(token).subject());
    }

    @Test
    void rejectsWrongIssuer() {

        String token = token(
                "https://evil.example.com",
                CLIENT_ID,
                "sub-123",
                new Date(System.currentTimeMillis() + 600_000)
        );

        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, assertThrows(
                AppException.class,
                () -> verifier.verify(token)
        ).getErrorCode());
    }

    @Test
    void rejectsWrongAudience() {

        String token = token(
                "https://accounts.google.com",
                "999999-other.apps.googleusercontent.com",
                "sub-123",
                new Date(System.currentTimeMillis() + 600_000)
        );

        AppException error = assertThrows(
                AppException.class,
                () -> verifier.verify(token)
        );
        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, error.getErrorCode());

        assertTrue(error.getMessage().contains("ứng dụng"));
    }

    @Test
    void rejectsExpiredToken() {

        String token = token(
                "https://accounts.google.com",
                CLIENT_ID,
                "sub-123",
                new Date(System.currentTimeMillis() - 120_000)
        );

        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, assertThrows(
                AppException.class,
                () -> verifier.verify(token)
        ).getErrorCode());
    }

    @Test
    void rejectsTokenSignedByAnotherKey() throws Exception {

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair attacker = generator.generateKeyPair();

        String token = Jwts.builder()
                .issuer("https://accounts.google.com")
                .subject("sub-123")
                .audience().add(CLIENT_ID).and()
                .expiration(new Date(System.currentTimeMillis() + 600_000))
                .header().keyId(KEY_ID).and()
                .signWith(attacker.getPrivate(), Jwts.SIG.RS256)
                .compact();

        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, assertThrows(
                AppException.class,
                () -> verifier.verify(token)
        ).getErrorCode());
    }

    @Test
    void rejectsMalformedToken() {

        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, assertThrows(
                AppException.class,
                () -> verifier.verify("khong-phai-jwt")
        ).getErrorCode());
    }

    @Test
    void rejectsBlankToken() {

        assertEquals(ErrorCode.INVALID_GOOGLE_TOKEN, assertThrows(
                AppException.class,
                () -> verifier.verify("  ")
        ).getErrorCode());
    }

    @Test
    void reportsNotConfiguredWhenClientIdMissing() {

        GoogleTokenVerifier unconfigured = new GoogleTokenVerifier(
                "",
                new GoogleJwksProvider("https://example.com/certs")
        );

        String token = token(
                "https://accounts.google.com",
                CLIENT_ID,
                "sub-123",
                new Date(System.currentTimeMillis() + 600_000)
        );

        assertEquals(ErrorCode.GOOGLE_NOT_CONFIGURED, assertThrows(
                AppException.class,
                () -> unconfigured.verify(token)
        ).getErrorCode());
    }

    @Test
    void doesNotExposeEmailAsVerifiedWhenClaimMissing() {

        String token = Jwts.builder()
                .issuer("https://accounts.google.com")
                .subject("sub-123")
                .audience().add(CLIENT_ID).and()
                .expiration(new Date(System.currentTimeMillis() + 600_000))
                .header().keyId(KEY_ID).and()
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();

        GoogleTokenVerifier.GoogleIdentity identity = verifier.verify(token);

        assertFalse(identity.emailVerified());
    }

    // ------------------------------------------------------------------

    /**
     * Token giong ID token cua Google: co kid trong header de server
     * chon dung khoa cong khai.
     */
    private static String token(
            String issuer,
            String audience,
            String subject,
            Date expiration
    ) {

        return Jwts.builder()
                .issuer(issuer)
                .subject(subject)
                .audience().add(audience).and()
                .expiration(expiration)
                .claim("email", "an.nguyen@gmail.com")
                .claim("email_verified", true)
                .claim("given_name", "An")
                .claim("family_name", "Nguyen")
                .claim("picture", "https://example.com/a.png")
                .header().keyId(KEY_ID).and()
                .signWith(keyPair.getPrivate(), Jwts.SIG.RS256)
                .compact();
    }
}
