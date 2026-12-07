package com.example.demo.dto.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

/**
 * DTO cho cac man quan tri noi dung: bo flashcard, de kiem tra, nhom.
 * Du lieu nam o schema cua tung service, gateway doc/ghi truc tiep qua SQL.
 */
public final class ContentDtos {

    private ContentDtos() {
    }

    // ---------------------------------------------------------- flashcard

    public record FlashcardSetRow(
            long id, long userId, String ownerName, String name, String description,
            String visibility, long cardCount, Instant createdAt, Instant updatedAt) {
    }

    public record FlashcardCardView(long id, String term, String definition, int sortOrder) {
    }

    public record FlashcardSetDetail(FlashcardSetRow set, List<FlashcardCardView> cards) {
    }

    public record CardInput(
            @NotBlank @Size(max = 500) String term,
            @NotBlank @Size(max = 2000) String definition) {
    }

    public record FlashcardSetCreate(
            @NotNull Long userId,
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String description,
            @Size(max = 10) String visibility,
            @Valid @Size(max = 500) List<CardInput> cards) {
    }

    public record FlashcardSetUpdate(
            @NotBlank @Size(max = 200) String name,
            @Size(max = 2000) String description,
            @Size(max = 10) String visibility) {
    }

    // ---------------------------------------------------------------- de

    public record TestRow(
            long id, long ownerUserId, String ownerName, String code, String title, String description,
            int durationSeconds, int questionCount, String status,
            boolean shuffleQuestions, boolean shuffleAnswers, boolean showResults,
            Instant publishedAt, Instant createdAt, Instant updatedAt) {
    }

    public record OptionView(long id, int order, String content, boolean correct) {
    }

    public record QuestionView(long id, int order, String content, List<OptionView> options) {
    }

    public record TestDetail(TestRow test, List<QuestionView> questions) {
    }

    public record OptionInput(@NotBlank String content, boolean correct) {
    }

    public record TestCreate(
            @NotNull Long ownerUserId,
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2000) String description,
            @NotNull @Min(1) Integer durationSeconds,
            Boolean shuffleQuestions,
            Boolean shuffleAnswers,
            Boolean showResults) {
    }

    /** {@code status}: null = giu nguyen; PUBLISHED can du cau hoi hop le. */
    public record TestUpdate(
            @NotBlank @Size(max = 200) String title,
            @NotBlank @Size(max = 2000) String description,
            @NotNull @Min(1) Integer durationSeconds,
            Boolean shuffleQuestions,
            Boolean shuffleAnswers,
            Boolean showResults,
            @Size(max = 20) String status) {
    }

    public record QuestionCreate(
            @NotBlank String content,
            @NotNull @Size(min = 2, max = 10) List<@Valid OptionInput> options) {
    }

    /** {@code options} null = chi sua noi dung cau hoi. */
    public record QuestionUpdate(
            @NotBlank String content,
            @Size(min = 2, max = 10) List<@Valid OptionInput> options) {
    }

    // -------------------------------------------------------------- nhom

    public record GroupRow(
            long id, String code, long ownerUserId, String ownerName, String name, String description,
            int maxMembers, long memberCount, boolean hasPassword, Instant createdAt) {
    }

    public record MemberView(long userId, String displayName, String role, Instant joinedAt) {
    }

    public record BlockView(long userId, String userName, Instant blockedAt) {
    }

    public record GroupDetail(GroupRow group, List<MemberView> members, List<BlockView> blocks) {
    }

    public record GroupCreate(
            @NotNull Long ownerUserId,
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @Min(2) @Max(500) Integer maxMembers,
            @Size(max = 50) String password) {
    }

    public record GroupUpdate(
            @NotBlank @Size(max = 100) String name,
            @Size(max = 500) String description,
            @NotNull @Min(2) @Max(500) Integer maxMembers,
            @Size(max = 50) String password,
            Boolean clearPassword) {
    }
}
