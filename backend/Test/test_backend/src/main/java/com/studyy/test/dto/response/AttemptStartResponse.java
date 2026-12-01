package com.studyy.test.dto.response;

import java.time.Instant;

public record AttemptStartResponse(

        Long attemptId,

        Long testId,

        Integer attemptNo,

        Integer totalQuestions,

        Instant startedAt,

        Instant expiresAt
) {
}