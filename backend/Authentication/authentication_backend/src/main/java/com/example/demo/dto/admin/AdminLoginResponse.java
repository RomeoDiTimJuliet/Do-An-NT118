package com.example.demo.dto.admin;

public record AdminLoginResponse(
        String username,
        String accessToken,
        String tokenType,
        long expiresInSeconds
) {}
