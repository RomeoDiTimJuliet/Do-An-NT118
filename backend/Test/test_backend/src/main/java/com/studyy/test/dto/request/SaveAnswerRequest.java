package com.studyy.test.dto.request;

import jakarta.validation.constraints.NotNull;

public record SaveAnswerRequest(

        @NotNull(message = "Câu hỏi không được để trống")
        Long questionId,

        @NotNull(message = "Đáp án được chọn không được để trống")
        Long selectedOptionId
) {
}