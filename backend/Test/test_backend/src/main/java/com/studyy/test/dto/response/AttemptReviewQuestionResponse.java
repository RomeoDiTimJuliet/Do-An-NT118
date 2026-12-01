package com.studyy.test.dto.response;

import java.util.List;

public record AttemptReviewQuestionResponse(

        Long questionId,

        Integer questionOrder,

        String content,

        Long selectedOptionId,

        Boolean correct,

        List<AttemptReviewOptionResponse> options
) {
}