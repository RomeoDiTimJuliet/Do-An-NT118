package com.doan.studyy.features.flashcard.data;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.doan.studyy.core.network.ApiCall;
import com.doan.studyy.core.network.ApiClient;
import com.doan.studyy.core.network.body.FlashcardResultBody;
import com.doan.studyy.data.local.db.StudyYDb;
import com.doan.studyy.data.model.FlashcardResultRemote;
import com.doan.studyy.data.model.FlashcardSetRemote;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;

/** Nguồn dữ liệu màn học thẻ: tải bộ thẻ, lưu tiến độ và kết quả vào RoomDB + server. */
public class FlashcardCardRepository extends FlashcardRepository {

    // ==================== KHỞI TẠO BIẾN CLASS ====================
    public FlashcardCardRepository(@NonNull Application application) {
        super(application);
    }


    // ==================== TIẾN ĐỘ & KẾT QUẢ CỤC BỘ (ROOMDB) ====================

    // Tải danh sách thẻ và tiến độ học dở dang (nếu có) từ RoomDB
    public void loadStudySessionFromDb(
            long setId,
            @Nullable long[] onlyIds,
            boolean reviewOnly,
            @NonNull BiConsumer<List<StudyYDb.FlashcardItem>, StudyYDb.FlashcardResultEntity> callback
    ) {
        DB_EXECUTOR.execute(() -> {
            List<StudyYDb.FlashcardItem> cards;
            if (reviewOnly) {
                cards = flashcardDao.getReviewCardsBySetId(setId);
            } else {
                cards = flashcardDao.getCardsBySetId(setId);
            }
            if (onlyIds != null && onlyIds.length > 0) {
                Set<Long> allowed = new HashSet<>();
                for (long id : onlyIds) {
                    allowed.add(id);
                }
                List<StudyYDb.FlashcardItem> filtered = new ArrayList<>();
                for (StudyYDb.FlashcardItem item : cards) {
                    if (allowed.contains(item.cardId)) {
                        filtered.add(item);
                    }
                }
                cards = filtered;
            }
            StudyYDb.FlashcardResultEntity active =
                    (reviewOnly || onlyIds != null) ? null : flashcardDao.getActiveResultBySetId(setId);
            final List<StudyYDb.FlashcardItem> finalCards = cards;
            MAIN_HANDLER.post(() -> callback.accept(finalCards, active));
        });
    }

    // Đặt lại toàn bộ cờ isReview của bộ thẻ về false khi bắt đầu lượt học mới
    public void resetReviewFlags(long setId) {
        DB_EXECUTOR.execute(() -> flashcardDao.resetReviewStateBySetId(setId));
    }

    // Cập nhật trạng thái cần ôn lại (isReview) cho một thẻ trong RoomDB
    public void updateCardReviewState(long cardId, boolean isReview) {
        DB_EXECUTOR.execute(() -> flashcardDao.updateReviewState(cardId, isReview));
    }

    // Lưu tiến độ đang học dở dang (currentIndex và recordedAt) vào RoomDB
    public void saveActiveProgress(
            long setId,
            int masteredCount,
            int reviewCount,
            int currentIndex,
            long recordedAt
    ) {
        DB_EXECUTOR.execute(() -> {
            StudyYDb.FlashcardResultEntity existing = flashcardDao.getActiveResultBySetId(setId);
            StudyYDb.FlashcardResultEntity entity = existing != null
                    ? existing
                    : new StudyYDb.FlashcardResultEntity();
            entity.setId = setId;
            entity.masteredCount = masteredCount;
            entity.reviewCount = reviewCount;
            entity.currentIndex = currentIndex;
            entity.recordedAt = recordedAt;
            flashcardDao.upsertResult(entity);
        });
    }

    // Xóa tiến độ dở dang và ghi nhận kết quả hoàn thành lượt học vào RoomDB
    public void saveCompletedResult(
            long setId,
            int masteredCount,
            int reviewCount,
            long recordedAt
    ) {
        DB_EXECUTOR.execute(() -> {
            flashcardDao.clearActiveResultBySetId(setId);
            flashcardDao.upsertResult(new StudyYDb.FlashcardResultEntity(
                    setId,
                    masteredCount,
                    reviewCount,
                    -1,
                    recordedAt
            ));
        });
    }


    // ==================== GỌI SERVER API & ĐỒNG BỘ ROOMDB ====================

    // Lấy chi tiết bộ thẻ từ server và đồng bộ lại vào RoomDB
    @NonNull
    public ApiCall<FlashcardSetRemote> getSet(long id) {
        return ApiClient.get().api().flashcardSet(id)
                .andThen(remote -> {
                    if (remote != null) {
                        cacheSetDetail(remote);
                    }
                });
    }

    // Gửi kết quả lượt học lên server
    @NonNull
    public ApiCall<FlashcardResultRemote> recordResult(
            long id,
            @NonNull FlashcardResultBody body
    ) {
        return ApiClient.get().api().recordFlashcardResult(id, body);
    }
}
