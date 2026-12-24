package com.studyy.test.dto;

import java.time.Instant;
import java.util.List;

public final class PublicTestDTO {

    private PublicTestDTO() {}

    public record TestSummaryResponse(

            Long id,

            String code,

            String title,

            String description,

            Integer durationSeconds,

            Integer questionCount,

            boolean shuffleQuestions,

            boolean shuffleAnswers,

            boolean showResults
    ) {
    }

    public record PublicTestDetailResponse(

            Long id,

            String code,

            String title,

            String description,

            Integer durationSeconds,

            Integer questionCount,

            Instant publishedAt,

            boolean shuffleQuestions,

            boolean shuffleAnswers,

            boolean showResults,

            List<PublicQuestionResponse> questions
    ) {
    }

    public record PublicQuestionResponse(

            Long id,

            Integer questionOrder,

            String content,

            List<PublicOptionResponse> options
    ) {
    }

    public record PublicOptionResponse(

            Long id,

            Integer optionOrder,

            String content
    ) {
    }
}
