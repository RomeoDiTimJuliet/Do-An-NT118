package com.example.demo.dto.admin;

public record AdminActionResult(
        String message,
        Long userId,
        String action
) {}
