package com.studyy.test.dto.response;

import java.util.List;

public record QuestionResponse(

        Long id,

        Integer questionOrder,

        String content,

        List<OptionResponse> options
) {
}