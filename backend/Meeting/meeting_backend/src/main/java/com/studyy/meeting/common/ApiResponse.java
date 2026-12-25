package com.studyy.meeting.common;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}