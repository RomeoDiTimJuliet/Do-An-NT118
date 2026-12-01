package com.studyy.test.dto.response;

import java.util.List;

public record PublicQuestionResponse(

        Long id,

        Integer questionOrder,

        String content,

        List<PublicOptionResponse> options
) {
}