package com.studyy.test.dto.response;

public record AttemptReviewOptionResponse(

        Long id,

        Integer optionOrder,

        String content,

        boolean selected,

        boolean correct
) {
}