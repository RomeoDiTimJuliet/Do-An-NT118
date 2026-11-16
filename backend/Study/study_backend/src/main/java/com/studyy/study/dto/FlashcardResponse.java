package com.studyy.study.dto;

public record FlashcardResponse(
        Long id,
        String term,
        String definition,
        int position,
        boolean hasFrontImage,
        boolean hasBackImage
) {
}
