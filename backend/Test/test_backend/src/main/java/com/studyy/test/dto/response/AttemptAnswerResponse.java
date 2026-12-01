package com.studyy.test.dto.response;

import java.time.Instant;

public record AttemptAnswerResponse(

        Long questionId,

        Long selectedOptionId,

        Instant answeredAt
) {
}