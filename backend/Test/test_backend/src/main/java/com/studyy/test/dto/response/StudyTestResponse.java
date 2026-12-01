package com.studyy.test.dto.response;

import com.studyy.test.enums.TestStatus;

import java.time.Instant;

public record StudyTestResponse(

        Long id,

        String code,

        String title,

        String description,

        Integer durationSeconds,

        Integer questionCount,

        TestStatus status,

        Instant publishedAt,

        Instant createdAt,

        Instant updatedAt

) {
}
