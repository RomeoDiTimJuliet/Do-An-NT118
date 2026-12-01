package com.studyy.test.dto.response;

import com.studyy.test.enums.TestAttemptClosedReason;

import java.time.Instant;

public record AttemptResultResponse(

        Long attemptId,

        Long testId,

        Integer attemptNo,

        Integer totalQuestions,

        Integer correctCount,

        Integer wrongCount,

        TestAttemptClosedReason closedReason,

        Instant startedAt,

        Instant submittedAt
) {
}