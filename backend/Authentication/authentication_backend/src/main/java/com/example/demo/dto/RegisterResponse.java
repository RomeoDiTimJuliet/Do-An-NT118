package com.example.demo.dto;

public record RegisterResponse(
        Long userId,
        String phoneNumber,
        boolean phoneVerified,
        boolean verificationRequired
) {}
