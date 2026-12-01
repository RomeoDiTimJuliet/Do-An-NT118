package com.studyy.test.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateOptionRequest(

        @Size(
                min = 1,
                message = "Nội dung đáp án không được để trống"
        )
        String content,

        Boolean correct
) {
}