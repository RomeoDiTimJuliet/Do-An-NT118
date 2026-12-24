package com.studyy.test.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class TestQuestionDTO {

    private TestQuestionDTO() {}

    // Questions

    public record CreateQuestionRequest(

            @NotBlank(message = "Nội dung câu hỏi không được để trống")
            String content
    ) {
    }

    public record UpdateQuestionRequest(

            @Size(
                    min = 1,
                    message = "Nội dung câu hỏi không được để trống"
            )
            String content
    ) {
    }

    public record QuestionResponse(

            Long id,

            Integer questionOrder,

            String content,

            List<OptionResponse> options
    ) {
    }

    // Options

    public record CreateOptionRequest(

            @NotBlank(message = "Nội dung đáp án không được để trống")
            String content,

            @NotNull(message = "Phải xác định đáp án đúng hay sai")
            Boolean correct
    ) {
    }

    public record UpdateOptionRequest(

            @Size(
                    min = 1,
                    message = "Nội dung đáp án không được để trống"
            )
            String content,

            Boolean correct
    ) {
    }

    public record OptionResponse(

            Long id,

            Integer optionOrder,

            String content,

            Boolean correct
    ) {
    }

    // Bulk creation

    public record BulkCreateQuestionsRequest(
            @NotEmpty(message = "Danh sách câu hỏi không được để trống")
            List<@Valid BulkQuestionRequest> questions
    ) {
    }

    public record BulkQuestionRequest(
            @NotBlank(message = "Nội dung câu hỏi không được để trống")
            String content,

            @NotEmpty(message = "Câu hỏi phải có ít nhất 2 đáp án")
            @Size(min = 2, message = "Câu hỏi phải có ít nhất 2 đáp án")
            List<@Valid BulkOptionRequest> options
    ) {
    }

    public record BulkOptionRequest(
            @NotBlank(message = "Nội dung đáp án không được để trống")
            String content,

            @NotNull(message = "Phải xác định đáp án đúng hay sai")
            Boolean correct
    ) {
    }
}
