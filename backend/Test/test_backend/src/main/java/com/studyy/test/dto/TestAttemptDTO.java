package com.studyy.test.dto;

import com.studyy.test.enums.TestAttemptClosedReason;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public final class TestAttemptDTO {

    private TestAttemptDTO() {}

    public record SaveAnswerRequest(

            @NotNull(message = "Câu hỏi không được để trống")
            Long questionId,

            @NotNull(message = "Đáp án được chọn không được để trống")
            Long selectedOptionId
    ) {
    }

    public record AttemptStartResponse(

            Long attemptId,

            Long testId,

            Integer attemptNo,

            Integer totalQuestions,

            Instant startedAt,

            Instant expiresAt
    ) {
    }

    public record AttemptAnswerResponse(

            Long questionId,

            Long selectedOptionId,

            Instant answeredAt
    ) {
    }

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

    public record AttemptMineItemResponse(
            Long attemptId,
            Long testId,
            String title,
            Integer correctCount,
            Integer totalQuestions,
            Instant submittedAt
    ) {
    }
}
