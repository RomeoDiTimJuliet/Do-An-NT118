package com.example.demo.service;

import com.example.demo.entity.User;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Date;

@Service
public class JwtService {

    /** Thoi gian song cua admin token (gio). */
    public static final long ADMIN_TOKEN_HOURS = 8;

    /**
     * Thoi gian song cua token lien ket so dien thoai (phut).
     *
     * Token nay chi duoc cap sau khi Google da xac minh danh tinh,
     * va chi dung cho dung mot viec: gan so dien thoai cho tai khoan
     * vua tao. Song ngan de neu lo bi lo thi thiet hai khong dang ke.
     */
    public static final long LINK_TOKEN_MINUTES = 15;

    private final SecretKey secretKey;

    public JwtService(
            @Value("${app.jwt.secret-base64}")
            String secretBase64
    ) {
        byte[] keyBytes = Decoders.BASE64.decode(secretBase64);

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret phải có ít nhất 32 byte"
            );
        }

        this.secretKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateAccessToken(User user, Long sessionId ) {

        Instant now = Instant.now();

        Instant expiration = now.plus(
                15, ChronoUnit.MINUTES
        );

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("sid", sessionId.toString()) //sid la ID
                .claim("type", "access")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims validateAccessToken(String token) {

        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!"access".equals(claims.get("type", String.class))) {
            throw new JwtException("Loại JWT không hợp lệ");
        }

        if (claims.getSubject() == null
                || claims.get("sid", String.class) == null) {
            throw new JwtException("JWT thiếu thông tin xác thực");
        }

        return claims;
    }

    // ------------------------------------------------------------------
    // Token rieng cho trang quan tri
    //
    // Khac hoan toan token nguoi dung: khong gan voi session trong DB,
    // co type = "admin" va song 8 gio. Token nguoi dung khong the dung
    // cho endpoint admin va nguoc lai.
    // ------------------------------------------------------------------

    public String generateAdminToken(String adminUsername) {

        Instant now = Instant.now();

        Instant expiration = now.plus(
                ADMIN_TOKEN_HOURS, ChronoUnit.HOURS
        );

        return Jwts.builder()
                .subject(adminUsername)
                .claim("type", "admin")
                .claim("role", "ADMIN")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims validateAdminToken(String token) {

        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!"admin".equals(claims.get("type", String.class))) {
            throw new JwtException("Loại JWT không hợp lệ");
        }

        if (claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JwtException("JWT thiếu thông tin xác thực");
        }

        return claims;
    }

    // ------------------------------------------------------------------
    // Token ngan han cho buoc lien ket so dien thoai
    //
    // Nguoi dung dang nhap Google lan dau chua co so dien thoai. Thay
    // vi cap session day du, may chu tra ve token nay (type = "phone_link")
    // kem co "lien ket bat buoc". Token khong dung duoc cho bat ky
    // endpoint nao ngoai POST /auth/oauth/google/phone.
    // ------------------------------------------------------------------

    public String generatePhoneLinkToken(User user) {

        Instant now = Instant.now();

        Instant expiration = now.plus(
                LINK_TOKEN_MINUTES, ChronoUnit.MINUTES
        );

        return Jwts.builder()
                .subject(user.getId().toString())
                .claim("type", "phone_link")
                .issuedAt(Date.from(now))
                .expiration(Date.from(expiration))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();
    }

    public Claims validatePhoneLinkToken(String token) {

        Claims claims = Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();

        if (!"phone_link".equals(claims.get("type", String.class))) {
            throw new JwtException("Loại JWT không hợp lệ");
        }

        if (claims.getSubject() == null || claims.getSubject().isBlank()) {
            throw new JwtException("JWT thiếu thông tin xác thực");
        }

        return claims;
    }
}
