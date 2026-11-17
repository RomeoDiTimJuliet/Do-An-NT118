package com.example.demo.security;

import com.example.demo.repository.AuthSessionRepository;
import com.example.demo.service.JwtService;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.Set;

public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final AuthSessionRepository authSessionRepository;

    public JwtAuthenticationFilter(
            JwtService jwtService,
            AuthSessionRepository authSessionRepository
    ) {
        this.jwtService = jwtService;
        this.authSessionRepository = authSessionRepository;
    }

    // Bỏ qua các endpoint xác thực công khai
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {

        return "POST".equals(request.getMethod())
                && Set.of(
                "/api/v1/auth/register",
                "/api/v1/auth/login",
                "/api/v1/auth/refresh",
                "/api/v1/auth/logout",
                "/api/v1/auth/totp/setup",
                "/api/v1/auth/totp/confirm",
                "/api/v1/auth/password/forgot",
                "/api/v1/auth/password/reset",
                "/api/v1/auth/oauth/google",
                "/api/v1/auth/oauth/google/phone",
                "/api/v1/auth/oauth/google/phone/resume",
                "/api/v1/auth/oauth/google/phone/confirm",
                "/api/v1/auth/passkeys/login/options",
                "/api/v1/auth/passkeys/login/finish"
        ).contains(request.getServletPath());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        String header = request.getHeader(HttpHeaders.AUTHORIZATION);

        // Không có Authorization: để Spring Security xử lý
        if (header == null) {
            filterChain.doFilter(request, response);
            return;
        }

        if (!header.startsWith("Bearer ")) {
            sendUnauthorized(response);
            return;
        }

        String token = header.substring(7).trim();

        Long userId;
        Long sessionId;

        // Kiểm tra JWT và lấy thông tin
        try {
            Claims claims = jwtService.validateAccessToken(token);

            userId = Long.parseLong(claims.getSubject());

            sessionId = Long.parseLong(
                    claims.get("sid", String.class)
            );

        } catch (JwtException | IllegalArgumentException ex) {
            SecurityContextHolder.clearContext();
            sendUnauthorized(response);
            return;
        }

        // Kiểm tra session trong PostgreSQL
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);

        boolean sessionValid = authSessionRepository
                .existsByIdAndUser_IdAndRevokedAtIsNullAndExpiresAtAfter(
                        sessionId,
                        userId,
                        now
                );

        if (!sessionValid) {
            SecurityContextHolder.clearContext();
            sendUnauthorized(response);
            return;
        }

        // Đăng ký thông tin người dùng đã xác thực
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userId.toString(),
                        null,
                        Collections.emptyList()
                );

        SecurityContextHolder.getContext()
                .setAuthentication(authentication);

        // Cho phép request tiếp tục đến Controller
        filterChain.doFilter(request, response);
    }

    private void sendUnauthorized(
            HttpServletResponse response
    ) throws IOException {

        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType("application/json;charset=UTF-8");

        response.getWriter().write(
                "{\"success\":false,"
                        + "\"message\":\"Access Token không hợp lệ hoặc đã hết hạn\","
                        + "\"data\":null}"
        );
    }
}