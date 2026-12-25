package com.studyy.flashcard.dto;

import com.studyy.flashcard.enums.FlashcardVisibility;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class FlashcardDTO {

    private FlashcardDTO() {}

    // Cards

    /** Nội dung một thẻ khi tạo hoặc sửa. */
    public record FlashcardInput(

            @NotBlank(message = "Thuật ngữ không được để trống")
            @Size(max = 500, message = "Thuật ngữ tối đa 500 ký tự")
            String term,

            @NotBlank(message = "Định nghĩa không được để trống")
            @Size(max = 2000, message = "Định nghĩa tối đa 2000 ký tự")
            String definition
    ) {
    }

    public record FlashcardResponse(
            Long id,
            String term,
            String definition,
            int position,
            boolean hasFrontImage,
            boolean hasBackImage
    ) {
    }

    // Sets

    public record FlashcardSetRequest(

            @NotBlank(message = "Tên bộ flashcard không được để trống")
            @Size(max = 200, message = "Tên bộ flashcard tối đa 200 ký tự")
            String name,

            @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
            String description,

            /** Bị bỏ qua: server luôn ghi {@code PUBLIC}. Giữ trường để tương thích app cũ. */
            FlashcardVisibility visibility,

            Long folderId,

            /** Tối đa 500 thẻ; null được hiểu là rỗng. */
            @Valid
            List<FlashcardInput> cards
    ) {
    }

    /** Sửa thông tin bộ thẻ. Trường null giữ nguyên giá trị cũ. Thẻ sửa qua endpoint riêng. */
    public record FlashcardSetUpdateRequest(

            @Size(max = 200, message = "Tên bộ flashcard tối đa 200 ký tự")
            String name,

            @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
            String description,

            FlashcardVisibility visibility,

            Long folderId
    ) {
    }

    /**
     * Bộ thẻ. {@code cards} rỗng trong danh sách thư viện, đầy đủ khi xem chi tiết;
     * {@code owner} cho biết người gọi có được sửa hay không.
     */
    public record FlashcardSetResponse(
            Long id,
            String name,
            String description,
            FlashcardVisibility visibility,
            boolean owner,
            Long folderId,
            int cardCount,
            List<FlashcardResponse> cards,
            Instant createdAt,
            Instant updatedAt
    ) {
    }

    /** Một trang thư viện; {@code total} là tổng số bộ khớp bộ lọc. */
    public record FlashcardPage(List<FlashcardSetResponse> items, long total, int page, int size) {
    }

    // Folders

    public record FlashcardFolderRequest(

            @NotBlank(message = "Tên thư mục không được để trống")
            @Size(max = 100, message = "Tên thư mục tối đa 100 ký tự")
            String name
    ) {
    }

    public record FlashcardFolderResponse(Long id, String name) {
    }

    // Study results

    /** Kết quả một lượt học: thẻ đã thuộc, thẻ cần ôn lại, thời gian và phiên học liên quan. */
    public record FlashcardResultRequest(
            List<Long> masteredCardIds,
            List<Long> reviewCardIds,
            Long durationSeconds,
            Long studySessionId
    ) {
    }

    public record FlashcardResultResponse(
            Long id,
            int mastered,
            int review,
            long durationSeconds,
            Instant createdAt
    ) {
    }

    /**
     * Thống kê một bộ thẻ của người gọi: số lượt ôn, tổng thời gian, tiến trình hiện
     * tại của từng thẻ ({@code masteredCards}/{@code reviewCards}) và kết quả lượt gần nhất.
     */
    public record FlashcardStatsResponse(
            int cardCount,
            int attempts,
            long totalDurationSeconds,
            int masteredCards,
            int reviewCards,
            int lastMastered,
            int lastReview,
            Instant lastStudiedAt
    ) {
    }
}
