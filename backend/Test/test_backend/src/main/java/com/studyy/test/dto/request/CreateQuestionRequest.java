package com.studyy.test.dto.request;

import jakarta.validation.constraints.NotBlank;

public record CreateQuestionRequest(

        @NotBlank(message = "Nội dung câu hỏi không được để trống")
        String content
) {
}
