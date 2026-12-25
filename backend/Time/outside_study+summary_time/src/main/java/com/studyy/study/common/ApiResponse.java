package com.studyy.study.common;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}