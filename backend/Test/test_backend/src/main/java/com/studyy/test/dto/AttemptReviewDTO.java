package com.studyy.test.dto;

import java.util.List;

public final class AttemptReviewDTO {

    private AttemptReviewDTO() {}

    public record AttemptReviewResponse(

            Long attemptId,

            Long testId,

            Integer totalQuestions,

            Integer correctCount,

            Integer wrongCount,

            List<AttemptReviewQuestionResponse> questions
    ) {
    }

    public record AttemptReviewQuestionResponse(

            Long questionId,

            Integer questionOrder,

            String content,

            Long selectedOptionId,

            Boolean correct,

            List<AttemptReviewOptionResponse> options
    ) {
    }

    public record AttemptReviewOptionResponse(

            Long id,

            Integer optionOrder,

            String content,

            boolean selected,

            boolean correct
    ) {
    }
}
