package com.doan.studyy.features.flashcard.data;

import android.app.Application;

import androidx.annotation.NonNull;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardStats;

import java.util.List;
import java.util.function.Consumer;

/** Nguồn dữ liệu màn kết quả flashcard: đọc thống kê RoomDB và đồng bộ server API. */
public class FlashcardResultsRepository extends FlashcardRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================

    /** Dữ liệu tóm tắt kết quả học đọc từ RoomDB. */
    public static final class CachedResultSummary {
        // số thẻ đã thuộc trong lần học gần nhất
        public final int masteredCount;
        // số thẻ cần ôn lại trong lần học gần nhất
        public final int reviewCount;
        // thời gian học của lượt gần nhất (giây)
        public final long runSeconds;
        // tổng thời gian học bộ thẻ tích lũy (giây)
        public final long totalSeconds;
        // danh sách id các thẻ đang được đánh dấu cần ôn lại
        @NonNull
        public final long[] reviewCardIds;

        public CachedResultSummary(
                int masteredCount,
                int reviewCount,
                long runSeconds,
                long totalSeconds,
                @NonNull long[] reviewCardIds
        ) {
            this.masteredCount = masteredCount;
            this.reviewCount = reviewCount;
            this.runSeconds = runSeconds;
            this.totalSeconds = totalSeconds;
            this.reviewCardIds = reviewCardIds;
        }
    }

    public FlashcardResultsRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== THỐNG KÊ CỤC BỘ (ROOMDB) ====================

    // Đọc kết quả lượt học gần nhất, tổng thời gian và danh sách thẻ cần ôn lại từ RoomDB
    public void loadCachedSummary(long setId, @NonNull Consumer<CachedResultSummary> callback) {
        DB_EXECUTOR.execute(() -> {
            StudyYDb.FlashcardResultEntity latest = flashcardDao.getLatestCompletedResultBySetId(setId);
            long totalSeconds = flashcardDao.getTotalCompletedSeconds(setId);
            List<StudyYDb.FlashcardItem> reviewCards = flashcardDao.getReviewCardsBySetId(setId);

            long[] reviewIds = new long[reviewCards.size()];
            for (int i = 0; i < reviewCards.size(); i++) {
                reviewIds[i] = reviewCards.get(i).cardId;
            }

            CachedResultSummary summary = new CachedResultSummary(
                    latest != null ? latest.masteredCount : 0,
                    latest != null ? latest.reviewCount : reviewCards.size(),
                    latest != null ? latest.recordedAt : 0L,
                    totalSeconds,
                    reviewIds
            );
            MAIN_HANDLER.post(() -> callback.accept(summary));
        });
    }

    // Xóa tiến độ học dở dang trong RoomDB khi người dùng chọn làm lại từ đầu
    public void clearActiveProgress(long setId) {
        DB_EXECUTOR.execute(() -> flashcardDao.clearActiveResultBySetId(setId));
    }


    // ==================== GỌI SERVER API ====================

    // Lấy thống kê tổng hợp của bộ thẻ từ server
    @NonNull
    public ApiCall<FlashcardStats> stats(long id) {
        return ApiClient.get().api().flashcardStats(id);
    }
}
