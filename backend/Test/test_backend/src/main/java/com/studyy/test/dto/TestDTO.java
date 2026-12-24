package com.studyy.test.dto;

import com.studyy.test.enums.TestStatus;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public final class TestDTO {

    private TestDTO() {}

    public record CreateTestRequest(

            @NotBlank(message = "Tên bài kiểm tra không được để trống")
            @Size(
                    max = 200,
                    message = "Tên bài kiểm tra tối đa 200 ký tự"
            )
            String title,

            @NotBlank(message = "Mô tả không được để trống")
            @Size(
                    max = 2000,
                    message = "Mô tả tối đa 2000 ký tự"
            )
            String description,

            @NotNull(message = "Thời gian làm bài không được để trống")
            @Positive(message = "Thời gian làm bài phải lớn hơn 0")
            Integer durationSeconds,

            Boolean shuffleQuestions,

            Boolean shuffleAnswers,

            Boolean showResults
    ) {
    }

    public record UpdateTestRequest(

            @Size(
                    min = 1,
                    max = 200,
                    message = "Tên bài kiểm tra phải từ 1 đến 200 ký tự"
            )
            String title,

            @Size(
                    min = 1,
                    max = 2000,
                    message = "Mô tả phải từ 1 đến 2000 ký tự"
            )
            String description,

            @Positive(message = "Thời gian làm bài phải lớn hơn 0")
            Integer durationSeconds,

            Boolean shuffleQuestions,

            Boolean shuffleAnswers,

            Boolean showResults
    ) {
    }

    public record StudyTestResponse(

            Long id,

            String code,

            String title,

            String description,

            Integer durationSeconds,

            Integer questionCount,

            TestStatus status,

            boolean shuffleQuestions,

            boolean shuffleAnswers,

            boolean showResults,

            Instant publishedAt,

            Instant createdAt,

            Instant updatedAt

    ) {
    }
}
