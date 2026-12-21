package com.example.demo.common;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {}
