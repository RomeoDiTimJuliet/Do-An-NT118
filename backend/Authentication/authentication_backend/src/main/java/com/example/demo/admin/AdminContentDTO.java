package com.example.demo.admin;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * DTO cho cac man quan tri noi dung: bo flashcard, de kiem tra, nhom.
 * Du lieu nam o schema cua tung service, gateway doc/ghi truc tiep qua SQL.
 */
public final class AdminContentDTO {

    private AdminContentDTO() {
    }

    // ---------------------------------------------------------- flashcard

    public record FlashcardSetRow(
            long id, long userId, String ownerName, String name, String description,
            String visibility, long cardCount, Instant createdAt, Instant updatedAt) {
    }

    public record FlashcardCardView(
            long id, String term, String definition, int sortOrder,
            boolean hasFrontImage, boolean hasBackImage) {
    }

    /** {@code warnings}: cac anh khong tai/xu ly duoc khi nhap (the van duoc tao). Rong khi chi xem. */
    public record FlashcardSetDetail(
            FlashcardSetRow set, List<FlashcardCardView> cards, List<String> warnings) {

        public FlashcardSetDetail(FlashcardSetRow set, List<FlashcardCardView> cards) {
            this(set, cards, List.of());
        }

        public FlashcardSetDetail withWarnings(List<String> warnings) {
            return new FlashcardSetDetail(set, cards, warnings);
        }
    }

    /**
     * Mot the. {@code frontImage}/{@code backImage} la URL http(s) cua anh (tuy chon); server
     * tai ve, cat vuong chinh giua roi luu. Chi dung khi tao/nhap, sua anh di qua endpoint rieng.
     */
    public record CardInput(
            @NotBlank @Size(max = 500) String term,
            @NotBlank @Size(max = 2000) String definition,
            @Size(max = 2000) String frontImage,
            @Size(max = 2000) String backImage) {
    }

    public record CardBulk(@NotEmpty @Size(max = 500) List<@Valid CardInput> cards) {
    }

    public record CardImportPreview(List<CardInput> cards, String format) {
    }

    public record ImageUrlRequest(@NotBlank @Size(max = 2000) String url) {
    }

    /** {@code userId} bo trong = tac gia "StudyY Official". */
    public record FlashcardSetCreate(
            Long userId,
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

    public record OptionInput(@NotBlank @Size(max = 1000) String content, boolean correct) {
    }

    /** {@code ownerUserId} bo trong = tac gia "StudyY Official". */
    public record TestCreate(
            Long ownerUserId,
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
            @NotBlank @Size(max = 2000) String content,
            @NotNull @Size(min = 2, max = 10) List<@Valid OptionInput> options) {
    }

    /** {@code options} null = chi sua noi dung cau hoi. */
    public record QuestionUpdate(
            @NotBlank @Size(max = 2000) String content,
            @Size(min = 2, max = 10) List<@Valid OptionInput> options) {
    }

    /** Them nhieu cau hoi mot lan (tat ca hoac khong). */
    public record QuestionBulk(@NotEmpty @Size(max = 500) List<@Valid QuestionCreate> questions) {
    }

    public record ParsedQuestion(String content, List<OptionInput> options) {
    }

    /** Ket qua doc tep (chua luu): admin chinh lai roi moi gui len bulk. */
    public record TestImportPreview(List<ParsedQuestion> questions, int skipped, String format) {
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

    /** {@code ownerUserId} bo trong = chu nhom "StudyY Official". */
    public record GroupCreate(
            Long ownerUserId,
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

    /** Số liệu cho các biểu đồ ở màn Tổng quan của webadmin. */
    public record OverviewStats(
            Totals totals,
            /** Đề theo trạng thái (DRAFT, PUBLISHED...). */
            Map<String, Long> testsByStatus,
            /** Bộ flashcard theo hiển thị (PUBLIC, PRIVATE). */
            Map<String, Long> setsByVisibility,
            /** Tiến độ học thẻ (MASTERED, REVIEW). */
            Map<String, Long> cardProgress,
            /** Lượt làm bài theo khoảng điểm: "0-20%", ... */
            Map<String, Long> scoreBuckets,
            /** Số phút học theo loại hoạt động (FLASHCARD, TEST, GROUP_STUDY, OUTSIDE_STUDY). */
            Map<String, Long> studyMinutesByActivity,
            List<Ranked> topTests,
            List<Ranked> topGroups,
            Daily daily) {

        public record Totals(
                long flashcardSets, long flashcards, long tests, long questions,
                long attempts, long groups, long groupMembers, long studySessions, long studyHours) {
        }

        /** Một dòng xếp hạng (đề nhiều lượt làm nhất, nhóm đông nhất). */
        public record Ranked(long id, String name, long value) {
        }

        /** Chuỗi theo ngày (giờ Việt Nam), cùng độ dài với {@code labels}. */
        public record Daily(
                List<String> labels, List<Long> newUsers, List<Long> testAttempts, List<Long> studyMinutes) {
        }
    }
}
