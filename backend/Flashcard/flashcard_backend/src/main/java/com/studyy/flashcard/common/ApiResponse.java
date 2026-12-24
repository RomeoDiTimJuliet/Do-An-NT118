package com.studyy.flashcard.common;

public record ApiResponse<T>(
        boolean success,
        String message,
        T data
) {
}
