package com.studyy.test.dto.response;

import java.util.List;

public record AttemptReviewResponse(

        Long attemptId,

        Long testId,

        Integer totalQuestions,

        Integer correctCount,

        Integer wrongCount,

        List<AttemptReviewQuestionResponse> questions
) {
}