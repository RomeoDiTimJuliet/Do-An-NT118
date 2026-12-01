package com.studyy.test.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;

@Service
public class JwtService {

    private final SecretKey secretKey;

    public JwtService(
            @Value("${app.jwt.secret}")
            String secret
    ) {
        this.secretKey = Keys.hmacShaKeyFor(
                secret.getBytes(
                        StandardCharsets.UTF_8
                )
        );
    }

    public Long extractUserId(
            String token
    ) {

        Claims claims =
                parseClaims(token);

        String tokenType =
                claims.get(
                        "type",
                        String.class
                );

        if (!"access".equals(tokenType)) {
            throw new JwtException(
                    "Token không phải Access Token"
            );
        }

        String subject =
                claims.getSubject();

        if (subject == null) {
            throw new JwtException(
                    "Token không chứa user id"
            );
        }

        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException exception) {
            throw new JwtException(
                    "User id trong token không hợp lệ"
            );
        }
    }

    private Claims parseClaims(
            String token
    ) {

        return Jwts
                .parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}