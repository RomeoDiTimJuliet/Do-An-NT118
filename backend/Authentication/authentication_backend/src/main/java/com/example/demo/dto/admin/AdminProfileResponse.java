package com.example.demo.dto.admin;

public record AdminProfileResponse(
        String username,
        String role,
        String tokenType
) {}
