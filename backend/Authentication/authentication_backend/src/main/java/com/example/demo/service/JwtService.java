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
}
