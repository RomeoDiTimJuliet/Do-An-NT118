package com.studyy.group.common;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}
