package com.studyy.test.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateQuestionRequest(

        @Size(
                min = 1,
                message = "Nội dung câu hỏi không được để trống"
        )
        String content
) {
}