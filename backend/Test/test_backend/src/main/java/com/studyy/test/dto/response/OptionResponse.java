package com.studyy.test.dto.response;

public record OptionResponse(

        Long id,

        Integer optionOrder,

        String content,

        Boolean correct
) {
}
