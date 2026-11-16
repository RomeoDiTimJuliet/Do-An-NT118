package com.studyy.study.dto;

import java.time.Instant;

public record FlashcardResultResponse(
        Long id,
        int mastered,
        int review,
        long durationSeconds,
        Instant createdAt
) {
}
